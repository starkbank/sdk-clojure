(ns starkbank.utils.rest
  (:require
   [core-clojure.utils.case :refer [cast-keys-to-kebab json-to-map]]
   [core-clojure.utils.request :as request]
   [core-clojure.utils.rest :as rest]
   [starkbank.settings :refer [settings]]))


(defn get-page [user path query]
  (rest/get-page (.host settings) (.sdk-version settings) user path query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn get-stream [user path query]
  (rest/get-stream (.host settings) (.sdk-version settings) user path query (.api-version settings) (.language settings) (.timeout settings)))

(defn get-id [user path id query]
  (rest/get-id (.host settings) (.sdk-version settings) user path id query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn get-content [user path id sub-resource query]
  (rest/get-content (.host settings) (.sdk-version settings) user path id sub-resource query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn get-sub-resource [user path id sub-resource query]
  (rest/get-sub-resource (.host settings) (.sdk-version settings) user path id sub-resource query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn get-public-key [user] 
  (rest/get-public-key (.host settings) (.sdk-version settings) user (.api-version settings) (.language settings) (.timeout settings))
)

(defn- unknown-error [message cause]
  (ex-info message {:errors [{:code "unknownError" :message message}]} cause))

(def ^:private failed-body-message "The Stark Bank public-key request failed with a body that is not a JSON object")

(defn- fetch-public-keys [user]
  (try
    (request/fetch (.host settings) (.sdk-version settings) user :get "public-key" "" {:limit 10}
                   (.api-version settings) (.language settings) (.timeout settings) "" true)
    ;; core-clojure leaks other statuses, transport failures and its own user/environment validation as a bare
    ;; IllegalArgumentException, the type of the invalid-signature error; type it so it is never read as one.
    (catch IllegalArgumentException e
      (throw (unknown-error (ex-message e) e)))
    ;; For a 400/500 the core parses the body as JSON and builds the error from it as an object: Jackson's
    ;; message quotes a piece of the body, and a JSON array or number makes the core's cast throw. The first is dropped.
    (catch com.fasterxml.jackson.core.JsonProcessingException _
      (throw (unknown-error failed-body-message nil)))
    ;; A ClassCastException message holds class names only, so it is safe to keep as the cause.
    (catch ClassCastException e
      (throw (unknown-error failed-body-message e)))))

(defn- parse-public-keys-body [content]
  ;; Jackson's message quotes a piece of the body, so it is dropped.
  (try
    (json-to-map content)
    (catch com.fasterxml.jackson.core.JsonProcessingException _
      (throw (unknown-error "The Stark Bank public-key response is not JSON" nil)))))

(defn get-public-keys
  "Every Stark Bank public key PEM the API lists, newest first, up to ten."
  [user]
  (let [public-keys (-> (fetch-public-keys user)
                        :content
                        parse-public-keys-body
                        cast-keys-to-kebab
                        :public-keys)]
    (when-not (sequential? public-keys)
      (throw (unknown-error "The Stark Bank public-key response has no publicKeys list" nil)))
    (mapv :content public-keys)))

(defn post [user resource-name payload query]
  (rest/post (.host settings) (.sdk-version settings) user resource-name payload query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn post-multi [user resource-name payload query]
  (rest/post-multi (.host settings) (.sdk-version settings) user resource-name payload query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn patch-multi [user resource-name payload query]
  (rest/patch-multi (.host settings) (.sdk-version settings) user resource-name payload query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn post-single [user resource-name payload query]
  (rest/post-single (.host settings) (.sdk-version settings) user resource-name payload query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn post-sub-resource [user resource-name id sub-resource payload query]
  (rest/post-sub-resource (.host settings) (.sdk-version settings) user resource-name id sub-resource payload query (.api-version settings) (.language settings) (.timeout settings))
  )

(defn delete-id [user path id]
    (rest/delete-id (.host settings) (.sdk-version settings) user path id (.api-version settings) (.language settings) (.timeout settings))
  )

(defn patch-id [user path payload id]
  (rest/patch-id (.host settings) (.sdk-version settings) user path payload id (.api-version settings) (.language settings) (.timeout settings))
  )

(defn get-raw [user path query prefix throw-error]
  (rest/get-raw (.host settings) (.sdk-version settings) user path query (.api-version settings) (.language settings) (.timeout settings) prefix throw-error)
  )

(defn post-raw [user resource-name payload query prefix throw-error]
    (rest/post-raw (.host settings) (.sdk-version settings) user resource-name payload query (.api-version settings) (.language settings) (.timeout settings) prefix throw-error)
  )

(defn patch-raw [user path payload query prefix throw-error]
  (rest/patch-raw (.host settings) (.sdk-version settings) user path payload query (.api-version settings) (.language settings) (.timeout settings) prefix throw-error)
  )

(defn put-raw [user path payload query prefix throw-error]
  (rest/put-raw (.host settings) (.sdk-version settings) user path payload query (.api-version settings) (.language settings) (.timeout settings) prefix throw-error)
  )

(defn delete-raw [user path prefix throw-error]
  (rest/delete-raw (.host settings) (.sdk-version settings) user path  (.api-version settings) (.language settings) (.timeout settings) prefix throw-error)
  ) 
