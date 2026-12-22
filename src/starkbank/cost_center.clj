(ns starkbank.cost-center
  "CostCenters group the PaymentRequests of your Workspace. Each cost center defines who can view and create
  requests in it, the approval rules every request must satisfy before it is paid, and an optional policy
  restricting which payment types and receivers are allowed.
  Approving, denying and scheduling payment requests is done exclusively in the Web Banking, so every payment
  goes through a manual check before it is sent.

  ## Parameters (required):
    - `:name` [string]: cost center name, unique in the Workspace. Must start with \"#\" and have only lowercase letters and numbers, with words separated by \"-\" or \"_\". ex: \"#marketing\"
    - `:users` [list of maps]: entities with access to the cost center and their permissions. Each map has `:id`, `:type` and `:permissions` keys and, on return, `:name`, `:email`, `:picture-url` and `:status` keys. ex: [{:id \"5656565656565656\" :type \"member\" :permissions [\"view\" \"request\"]}]
    - `:rules` [list of maps]: approval rules. At least one rule must have :amount-trigger 1. Each map has `:name`, `:amount-trigger`, `:approvals-required` and `:eligibles` keys. Each eligible is a map with `:id` and `:type` keys and, on return, `:name`, `:email`, `:picture-url` and `:status` keys. ex: [{:name \"Default\" :amount-trigger 1 :approvals-required 1 :eligibles [{:id \"5656565656565656\" :type \"member\"}]}]
    - `:self-approval` [boolean]: whether the entity that created a payment request can also approve it. When false, make sure each rule has enough other eligibles. ex: false

  ## Parameters (optional):
    - `:policy` [map, default nil]: restrictions on the payment types and receivers allowed in the cost center. Keys are `:payment-types`, `:allowed-tax-ids`, `:allowed-pix-keys` and `:allowed-accounts`. Each allowed account is a map with `:bank-code`, `:branch-code`, `:account-number` and `:tax-id` keys. ex: {:payment-types [\"transfer\"]}

  ## Attributes (return-only):
    - `:id` [string, default nil]: unique id returned when the cost center is created. ex: \"5656565656565656\"
    - `:email-boxes` [list of maps, default nil]: email boxes bound to the cost center. Only returned when \"emailBoxes\" is passed in the expand parameter, and on create and update responses.
    - `:badge-count` [integer, default nil]: number of payment requests in the cost center awaiting an action from the user making the call. ex: 0
    - `:created` [string, default nil]: creation datetime for the cost center. ex: \"2020-03-10T10:30:00.000000+00:00\"
    - `:updated` [string, default nil]: latest update datetime for the cost center. ex: \"2020-03-10T10:30:00.000000+00:00\""
  (:refer-clojure :exclude [get update])
  (:require [starkbank.settings :refer [credentials]]
            [starkbank.utils.rest :refer [delete-id get-id get-page get-stream
                                          patch-id post-single]]))

(defn- resource []
  "cost-center")

(defn create
  "Send a single CostCenter for creation in the Stark Bank API

  ## Parameters (required):
    - `:name` [string]: cost center name, unique in the Workspace. Must start with \"#\" and have only lowercase letters and numbers, with words separated by \"-\" or \"_\". ex: \"#marketing\"
    - `:users` [list of maps]: entities with access to the cost center and their permissions. Each map has `:id`, `:type` and `:permissions` keys. ex: [{:id \"5656565656565656\" :type \"member\" :permissions [\"view\" \"request\"]}]
    - `:rules` [list of maps]: approval rules. At least one rule must have :amount-trigger 1. Each map has `:name`, `:amount-trigger`, `:approvals-required` and `:eligibles` keys. Each eligible is a map with `:id` and `:type` keys. ex: [{:name \"Default\" :amount-trigger 1 :approvals-required 1 :eligibles [{:id \"5656565656565656\" :type \"member\"}]}]
    - `:self-approval` [boolean]: whether the entity that created a payment request can also approve it. ex: false

  ## Parameters (optional):
    - `:policy` [map, default nil]: restrictions on the payment types and receivers allowed in the cost center. Keys are `:payment-types`, `:allowed-tax-ids`, `:allowed-pix-keys` and `:allowed-accounts`. ex: {:payment-types [\"transfer\"]}
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - CostCenter map with updated attributes"
  ([center-params]
    (-> (post-single @credentials (resource) center-params {})))

  ([center-params, user]
    (-> (post-single user (resource) center-params {}))))

(defn get
  "Receive a single CostCenter map previously created in the Stark Bank API by passing its id

  ## Parameters (required):
    - `:id` [string]: map unique id. ex: \"5656565656565656\"

  ## Options:
    - `:expand` [list of strings, default nil]: fields to expand information. Options: [\"emailBoxes\"]
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - CostCenter map with updated attributes"
  ([id]
    (-> (get-id @credentials (resource) id {})))

  ([id, params]
    (-> (get-id @credentials (resource) id params)))

  ([id, params, user]
    (-> (get-id user (resource) id params))))

(defn query
  "Receive a stream of CostCenter maps previously created in the Stark Bank API.
  Use this function instead of page if you want to stream the objects without worrying about cursors and pagination.
  When searching, matches may be spread across pages, so leave :limit as nil to read every page.

  ## Options:
    - `:limit` [integer, default nil]: maximum number of maps to be retrieved. Unlimited if nil. ex: 35
    - `:ids` [list of strings, default nil]: list of ids to filter retrieved objects. ex: [\"5656565656565656\", \"4545454545454545\"]
    - `:search` [string, default nil]: search cost centers by name. ex: \"#marketing\"
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - stream of CostCenter maps with updated attributes"
  ([]
    (-> (get-stream @credentials (resource) {})))

  ([params]
    (-> (get-stream @credentials (resource) params)))

  ([params, user]
    (-> (get-stream user (resource) params))))

(defn page
  "Receive a list of up to 100 CostCenter maps previously created in the Stark Bank API and the cursor to the next page.
  Use this function instead of query if you want to manually page your requests.
  When searching, matches may be spread across pages, so keep following the cursor until it is nil.

  ## Options:
    - `:cursor` [string, default nil]: cursor returned on the previous page function call
    - `:limit` [integer, default 100]: maximum number of maps to be retrieved. It must be an integer between 1 and 100. ex: 50
    - `:ids` [list of strings, default nil]: list of ids to filter retrieved objects. ex: [\"5656565656565656\", \"4545454545454545\"]
    - `:search` [string, default nil]: search cost centers by name. ex: \"#marketing\"
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - map with :centers and :cursor:
      - `:centers`: list of CostCenter maps with updated attributes
      - `:cursor`: cursor string to retrieve the next page of centers"
  ([]
   (-> (get-page @credentials (resource) {})))

  ([params]
   (-> (get-page @credentials (resource) params)))

  ([params, user]
   (-> (get-page user (resource) params))))

(defn update
  "Update a CostCenter by passing its id. At least one parameter must be informed, and the ones left out are kept unchanged.
  :users and :rules replace the whole list, so send every user or rule the cost center must keep.
  A partial :policy clears the restrictions it leaves out. To remove all restrictions, send a policy with every list empty.

  ## Parameters (required):
    - `:id` [string]: CostCenter id. ex: \"5656565656565656\"

  ## Parameters (optional):
    - `:name` [string, default nil]: new cost center name, following the same format as on creation. ex: \"#marketing-latam\"
    - `:users` [list of maps, default nil]: new list of entities with access to the cost center.
    - `:rules` [list of maps, default nil]: new list of approval rules, following the same constraints as on creation.
    - `:self-approval` [boolean, default nil]: whether the entity that created a payment request can also approve it. ex: true
    - `:policy` [map, default nil]: new policy. ex: {:payment-types [\"transfer\" \"boleto-payment\"]}
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - target CostCenter with updated attributes"
  ([id, params]
    (-> (patch-id @credentials (resource) params id)))

  ([id, params, user]
    (-> (patch-id user (resource) params id))))

(defn delete
  "Delete a CostCenter previously created in the Stark Bank API. This action cannot be undone.
  Payment requests still pending in the cost center are not canceled, so resolve them before deleting it.

  ## Parameters (required):
    - `:id` [string]: CostCenter unique id. ex: \"5656565656565656\"

  ## Options:
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - deleted CostCenter map"
  ([id]
    (-> (delete-id @credentials (resource) id)))

  ([id, user]
    (-> (delete-id user (resource) id))))
