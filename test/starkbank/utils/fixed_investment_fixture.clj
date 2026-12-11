(ns starkbank.utils.fixed-investment-fixture
  (:require [clojure.string :as str]
            [starkbank.fixed-investment :as fixed-investment]))

(def max-polls 24)
(def poll-millis 5000)
(def max-read-attempts 3)

(def ^:private timeout-class-names
  #{"java.net.SocketTimeoutException" "org.apache.http.conn.ConnectTimeoutException"})

(def ^:private server-error-codes
  #{"unknownError" "internalServerError"})

(defn- timeout-cause? [cause]
  (or (contains? timeout-class-names (.getName (class cause)))
      (and (instance? IllegalArgumentException cause)
           (boolean (some #(str/includes? (str (ex-message cause)) (str "getData for class " %))
                          timeout-class-names)))))

(defn connect-timeout?
  "True when the error is the sandbox connection that never opened.
  The core's request/fetch catches every exception and calls .getData on it, so a timeout surfaces as
  IllegalArgumentException \"No matching field found: getData for class java.net.SocketTimeoutException\",
  with no cause and without the original \"Connect timed out\" message. A read timeout produces the
  same exception, so both are retried; that is safe because only reads go through this fixture.
  Refused connections, DNS failures, 4xx and 5xx answers are other exception types and are not retried."
  [error]
  (boolean (some timeout-cause? (take-while some? (iterate ex-cause error)))))

(defn input-error?
  "True when the errors come from a 400 answered by the API. ex-info with codes the core builds
  for 500 answers does not count."
  [errors]
  (boolean (and (seq errors)
                (every? #(not (contains? server-error-codes (:code %))) errors))))

(defn input-errors
  "Runs the write or read that must be rejected and returns the API errors, or nil when it was accepted.
  Any other failure propagates, so a connect timeout stays an exception that retry-read can retry."
  [run]
  (try
    (run)
    nil
    (catch clojure.lang.ExceptionInfo error
      (:errors (ex-data error)))))

(defn new-investment [amount]
  {:amount amount :type "deposit" :tags ["clojure-sdk" "test"]})

(defn withdrawal [id remaining-amount]
  {:id id :amount remaining-amount})

(defn retry-read
  "Runs a read-only callback up to max-read-attempts times, rerunning only on a connect timeout.
  The callback returns its result instead of asserting, so the timeout is not hidden behind a failed
  assertion, and it must realize lazy streams before returning. Tests that create or patch never go
  through here, since repeating them could duplicate a write."
  [read]
  (loop [attempt 1]
    (let [result (try
                   {:value (read)}
                   (catch Exception error
                     (when (or (>= attempt max-read-attempts) (not (connect-timeout? error)))
                       (throw error))
                     {:retry true}))]
      (cond
        (:retry result) (do (println "sandbox unreachable, retrying")
                            (recur (inc attempt)))
        :else (:value result)))))

(defn wait-for-status
  "Polls get until the investment reaches the status and returns it."
  ([id status]
   (wait-for-status id status fixed-investment/get poll-millis))

  ([id status fetch sleep-millis]
   ; investments change status asynchronously, ~25s in sandbox for both "active" and "voided"; the limit counts
   ; polls instead of wall-clock time so that one stalled connection does not use up the whole wait
   (loop [poll 0]
     (when (>= poll max-polls)
       (throw (ex-info (str "investment " id " did not reach " status " in " max-polls " polls") {})))
     (let [investment (try
                        (fetch id)
                        (catch Exception error
                          (when-not (connect-timeout? error)
                            (throw error))
                          nil))]
       (cond
         (= status (:status investment)) investment
         :else (do (Thread/sleep sleep-millis)
                   (recur (inc poll))))))))

(defn create-active-investment [amount]
  (-> (fixed-investment/create [(new-investment amount)])
      (first)
      (:id)
      (wait-for-status "active")))

(defn page-ids
  "Ids from up to `pages` pages of `page`, stopping at the last page."
  [page params pages]
  (loop [params params
         pages pages
         ids []]
    (let [{:keys [cursor content]} (when (pos? pages) (page params))
          ids (into ids (map :id content))]
      (cond
        (or (zero? pages) (empty? cursor)) ids
        :else (recur (assoc params :cursor cursor) (dec pages) ids)))))
