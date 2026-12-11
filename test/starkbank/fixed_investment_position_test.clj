(ns starkbank.fixed-investment-position-test
  (:use [clojure.test])
  (:require [clj-http.client :as client]
            [starkbank.fixed-investment :as fixed-investment]
            [starkbank.utils.fixed-investment-fixture :as fixture])
  (:import [java.time LocalDate]))

(def position-keys
  [:initial-nominal-amount :deposited-amount :withdrawn-amount :yield-amount
   :final-nominal-amount :ir-preview :regressive-and-fee-preview])

(defn- use-sandbox-user []
  ; resolved on demand so that the local test runs without SANDBOX_ID and SANDBOX_PRIVATE_KEY
  ((requiring-resolve 'starkbank.utils.user/set-project)))

(defn- assert-position [position]
  (is (map? position))
  (is (= (set position-keys) (set (keys position))))
  (doseq [position-key position-keys]
    (is (integer? (position-key position)))))

(deftest position-of-the-last-30-days
  (testing "position between two dates 30 days apart"
    (use-sandbox-user)
    (def before (LocalDate/now))
    (def position (fixture/retry-read
                   #(fixed-investment/position {:after (str (.minusDays before 30)) :before (str before)})))
    (assert-position position)))

(deftest position-with-string-dates
  (testing "position between two dates as strings"
    (use-sandbox-user)
    (def before (LocalDate/now))
    (def position (fixture/retry-read
                   #(fixed-investment/position {:after (str (.minusDays before 1)) :before (str before)})))
    (assert-position position)))

(deftest position-without-after-or-before
  (testing "position without a date fails before any request"
    (def requests (atom 0))
    (with-redefs [client/get (fn [& _] (swap! requests inc) {:status 200 :body "{}"})]
      (doseq [params [{} {:after "2026-11-26"} {:before "2026-11-26"} {:after "" :before "2026-11-26"}]]
        (def errors (fixture/input-errors #(fixed-investment/position params)))
        (is (= "inputError" (:code (first errors))) (str "params " (pr-str params)))))
    (is (= 0 @requests))))
