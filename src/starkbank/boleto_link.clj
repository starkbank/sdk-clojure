(ns starkbank.boleto-link
  "A BoletoLink is the page where a payer sees every boleto issued to them. The 'create' function asks the Stark Bank API
  for the link of a BoletoCustomer; asking again for the same customer returns the same link.
  The link never expires and cannot be revoked: send it only to the payer.

  ## Attributes (return-only):
    - `:id` [string]: unique id of the link, 32 lowercase hex characters. ex: \"0123456789abcdef0123456789abcdef\"
    - `:url` [string]: payer page. ex: \"https://boleto.starkbank.com/boletolink/0123456789abcdef0123456789abcdef\""
  (:require [starkbank.utils.rest :refer [post-raw]]
            [starkbank.settings :refer [credentials]]))

(defn- payload [customer-id emails]
  ;; The API rejects a null or empty emails list, so the key is left out when there is none.
  (cond-> {:customer-id customer-id}
    (seq emails) (assoc :emails emails)))

(defn create
  "Create the BoletoLink of a BoletoCustomer. Each call with emails sends the link to each address again;
  any invalid address fails the whole call.

  ## Parameters (required):
    - `customer-id` [string]: id of the BoletoCustomer. ex: \"5656565656565656\"

  ## Parameters (optional):
    - `emails` [list of strings, default nil]: addresses to send the link to. ex: [\"tony@stark.com\"]

  ## Options:
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - BoletoLink map with :id and :url"
  ([customer-id]
   (create customer-id nil @credentials))

  ([customer-id, emails]
   (create customer-id emails @credentials))

  ([customer-id, emails, user]
   ;; Explicit path, empty prefix and errors raised: the resource name would build a path the gateway does not route.
   (-> (post-raw user "boleto-link" (payload customer-id emails) {} "" true)
       :content
       :sharedlink)))
