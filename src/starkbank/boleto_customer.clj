(ns starkbank.boleto-customer
  "The payer of your boletos. A BoletoCustomer is created with the first boleto issued to a tax ID and updated with
  the name and address of the next boletos issued to it. Use its id to create a boleto link with starkbank.boleto-link/create.

  ## Attributes (return-only):
    - `:id` [string]: unique id of the customer. ex: \"5656565656565656\"
    - `:name` [string]: customer full name. ex: \"Anthony Edward Stark\"
    - `:tax-id` [string]: customer CPF or CNPJ. ex: \"012.345.678-90\"
    - `:email` [string, default nil]: customer email. ex: \"tony@stark.com\"
    - `:phone` [string, default nil]: customer phone. ex: \"+5511999999999\"
    - `:tags` [list of strings]: list of strings for tagging. ex: [\"tony\", \"stark\"]
    - `:address` [map]: customer address with :street-line1, :street-line2, :district, :city, :zip-code and :state-code
    - `:charge-count` [map]: number of boletos of this customer. Keys: :pending and :overdue. ex: {:pending 2, :overdue 1}"
  (:refer-clojure :exclude [get set])
  (:require [starkbank.utils.rest :refer [get-raw]]
            [starkbank.settings :refer [credentials]]))

(def ^:private max-limit 100)

(defn- fetch
  ;; Explicit paths, empty prefix and errors raised: the resource name would build a path the gateway does not route.
  ;; Only these filters are sent: status combined with tax-id or tags makes the API answer 500.
  [user params]
  (-> (get-raw user "boleto/customer" (select-keys params [:tax-id :tags :limit :cursor]) "" true)
      :content))

(defn- stream [user params]
  (let [limit (:limit params)
        response (fetch user (if limit (assoc params :limit (min limit max-limit)) params))
        cursor (:cursor response)
        remaining (when limit (- limit max-limit))
        customers (:customers response)]
    (lazy-seq
     (concat customers
             (when (and cursor (or (nil? limit) (pos? remaining)))
               (stream user (assoc params :cursor cursor :limit remaining)))))))

(defn query
  "Receive a stream of BoletoCustomer maps in the Stark Bank API.
  Use this function instead of page if you want to stream the objects without worrying about cursors and pagination.

  ## Options:
    - `:limit` [integer, default nil]: maximum number of maps to be retrieved. Unlimited if nil. ex: 35
    - `:tax-id` [string, default nil]: filter for the customer's tax ID. ex: \"012.345.678-90\"
    - `:tags` [list of strings, default nil]: tags to filter retrieved maps. ex: [\"tony\", \"stark\"]
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - stream of BoletoCustomer maps"
  ([]
   (stream @credentials {}))

  ([params]
   (stream @credentials params))

  ([params, user]
   (stream user params)))

(defn page
  "Receive a list of up to 100 BoletoCustomer maps in the Stark Bank API and the cursor to the next page.
  Use this function instead of query if you want to manually page your requests.

  ## Options:
    - `:cursor` [string, default nil]: cursor returned on the previous page function call
    - `:limit` [integer, default nil]: maximum number of maps to be retrieved, from 1 to 100. ex: 35
    - `:tax-id` [string, default nil]: filter for the customer's tax ID. ex: \"012.345.678-90\"
    - `:tags` [list of strings, default nil]: tags to filter retrieved maps. ex: [\"tony\", \"stark\"]
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - map with :content and :cursor:
    - `:content`: list of BoletoCustomer maps
    - `:cursor`: cursor string to retrieve the next page of customers"
  ([]
   (page {} @credentials))

  ([params]
   (page params @credentials))

  ([params, user]
   (let [response (fetch user params)]
     {:cursor (:cursor response)
      :content (:customers response)})))

(defn get
  "Receive a single BoletoCustomer map by passing its id

  ## Parameters (required):
    - `:id` [string]: map unique id. ex: \"5656565656565656\"

  ## Options:
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - BoletoCustomer map with updated attributes"
  ([id]
   (get id @credentials))

  ([id, user]
   (-> (get-raw user (str "boleto/customer/" id) {} "" true)
       :content
       :customer)))
