(ns starkbank.fixed-investment
  "A FixedInvestment applies your account balance in a digital fixed income product indexed to the CDI.
  When you initialize a FixedInvestment map, the entity will not be automatically
  created in the Stark Bank API. The 'create' function sends the maps
  to the Stark Bank API and returns the list of created maps.
  Investments can be created at any time, but they only start to yield on the same day when created
  on a business day from 10 AM to 5 PM, Brasilia time (GMT-3). Investments created outside this window
  start to yield on the next business day. The minimum amount to be invested is 100000 (= R$ 1,000.00),
  and a partial withdrawal must leave at least 100000 (= R$ 1,000.00) in the investment.

  ## Parameters (required):
    - `:amount` [integer]: amount available in the investment in cents. It changes with the yield, the taxes and every withdrawal. ex: 101360 (= R$ 1,013.60)
    - `:type` [string]: investment type. Options: \"deposit\" (uses the account balance)

  ## Parameters (optional):
    - `:due` [string, default nil]: due datetime of the investment. If not informed, it is set by Stark Bank. ex: \"2027-11-13T09:30:00.000+00:00\"
    - `:tags` [list of strings, default nil]: list of strings for reference when searching for investments. ex: [\"reserve\", \"monthly\"]

  ## Attributes (return-only):
    - `:id` [string]: unique id returned when the FixedInvestment is created. ex: \"5656565656565656\"
    - `:nominal-amount` [integer]: amount originally invested in cents. It does not change after withdrawals. ex: 100000 (= R$ 1,000.00)
    - `:yield-amount` [integer]: gross yield of the investment in cents. ex: 1754 (= R$ 17.54)
    - `:tax` [integer]: total amount of taxes in cents, the sum of the amounts in taxes. ex: 394 (= R$ 3.94)
    - `:taxes` [list of maps]: list of taxes with type and amount. ex: [{:type \"ir\" :amount 394}]
    - `:start-date` [string]: date the investment starts to yield. ex: \"2025-02-13\"
    - `:interest` [float]: percentage of the index paid by the investment. ex: 100 (= 100% of the CDI)
    - `:interest-type` [string]: index the investment yields over. ex: \"cdi\"
    - `:status` [string]: current FixedInvestment status. ex: \"processing\", \"active\", \"failed\" or \"voided\"
    - `:transactions` [list of maps]: ledger transactions linked to the investment. The first one is the deposit into the investment, and each following one is a withdrawal. ex: [{:id \"5656565656565656\"}]
    - `:created` [string]: creation datetime for the FixedInvestment. ex: \"2020-03-10T10:30:00.000000+00:00\"
    - `:updated` [string]: latest update datetime for the FixedInvestment. ex: \"2020-03-10T10:30:00.000000+00:00\""
  (:refer-clojure :exclude [get set update])
  (:require [starkbank.utils.rest :refer [get-id get-page get-raw get-stream
                                          patch-multi post-multi]]
            [starkbank.settings :refer [credentials]]))

(defn- resource []
  "fixed-investment")

(defn- input-error [message]
  (ex-info message {:errors [{:code "inputError" :message message}]}))

(defn- check-position-dates [params]
  ; fails before any request: both dates must be present and in the YYYY-MM-DD format; the order between
  ; them is checked by the API
  (doseq [date-key [:after :before]]
    (let [date (str (date-key params))]
      (when (empty? date)
        (throw (input-error (str "FixedInvestment position requires " date-key))))
      (try
        (java.time.LocalDate/parse date)
        (catch java.time.format.DateTimeParseException _
          (throw (input-error (str "FixedInvestment position " date-key " must be a YYYY-MM-DD date, got "
                                   (pr-str date)))))))))

(defn- get-position [user params]
  (check-position-dates params)
  (-> (get-raw user "fixed-investment/position" (select-keys params [:after :before]) "" true)
      (:content)
      (:response)))

(defn create
  "Send a list of FixedInvestment maps for creation in the Stark Bank API

  ## Parameters (required):
    - `investments` [list of FixedInvestment maps]: list of FixedInvestment maps to be created in the API

  ## Options:
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - list of FixedInvestment maps with updated attributes"
  ([investments]
   (-> (post-multi @credentials (resource) investments {})))

  ([investments, user]
   (-> (post-multi user (resource) investments {}))))

(defn patch
  "Withdraw from one or more FixedInvestments by setting the amount that remains in each of them.
  The difference is withdrawn. The investment stays active while the withdrawal is processed,
  and a full withdrawal makes it voided.

  ## Parameters (required):
    - `investments` [list of maps]: list of withdrawals, each with the investment `:id` and the `:amount` in cents that remains in it. Send 0 to withdraw everything. For a partial withdrawal, at least 100000 (= R$ 1,000.00) must remain. ex: [{:id \"5656565656565656\" :amount 500000}]

  ## Options:
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - list of FixedInvestment maps with updated attributes"
  ([investments]
   (-> (patch-multi @credentials (resource) investments {})))

  ([investments, user]
   (-> (patch-multi user (resource) investments {}))))

(defn get
  "Receive a single FixedInvestment map previously created in the Stark Bank API by passing its id

  ## Parameters (required):
    - `:id` [string]: map unique id. ex: \"5656565656565656\"

  ## Options:
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - FixedInvestment map with updated attributes"
  ([id]
   (-> (get-id @credentials (resource) id {})))

  ([id, user]
   (-> (get-id user (resource) id {}))))

(defn query
  "Receive a stream of FixedInvestment maps previously created in the Stark Bank API.
  Use this function instead of page if you want to stream the objects without worrying about cursors and pagination.

  ## Options:
    - `:limit` [integer, default nil]: maximum number of maps to be retrieved. Unlimited if nil. ex: 35
    - `:after` [string, default nil]: date filter for maps created only after specified date. ex: \"2020-03-10\"
    - `:before` [string, default nil]: date filter for maps created only before specified date. ex: \"2020-03-10\"
    - `:status` [list of strings, default nil]: filter for status of retrieved maps. ex: [\"active\", \"voided\"]
    - `:sort` [string, default \"-created\"]: sort order considered in response. Valid options are \"created\" or \"-created\".
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - stream of FixedInvestment maps with updated attributes"
  ([]
   (-> (get-stream @credentials (resource) {})))

  ([params]
   (-> (get-stream @credentials (resource) params)))

  ([params, user]
   (-> (get-stream user (resource) params))))

(defn page
  "Receive a list of up to 100 FixedInvestment maps previously created in the Stark Bank API and the cursor to the next page.
  Use this function instead of query if you want to manually page your requests.

  ## Options:
    - `:cursor` [string, default nil]: cursor returned on the previous page function call
    - `:limit` [integer, default 100]: maximum number of maps to be retrieved. It must be an integer between 1 and 100. ex: 50
    - `:after` [string, default nil]: date filter for maps created only after specified date. ex: \"2020-03-10\"
    - `:before` [string, default nil]: date filter for maps created only before specified date. ex: \"2020-03-10\"
    - `:status` [list of strings, default nil]: filter for status of retrieved maps. ex: [\"active\", \"voided\"]
    - `:sort` [string, default \"-created\"]: sort order considered in response. Valid options are \"created\" or \"-created\".
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - map with :content and :cursor:
      - `:content`: list of FixedInvestment maps with updated attributes
      - `:cursor`: cursor string to retrieve the next page of FixedInvestments"
  ([]
   (-> (get-page @credentials (resource) {})))

  ([params]
   (-> (get-page @credentials (resource) params)))

  ([params, user]
   (-> (get-page user (resource) params))))

(defn position
  "Receive the consolidated position of your FixedInvestments between two dates.
  Both dates are required: a call without them throws before any request is sent.

  ## Parameters (required):
    - `:after` [string]: start date of the position. ex: \"2026-11-26\"
    - `:before` [string]: end date of the position. ex: \"2027-11-26\"

  ## Options:
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - FixedInvestment position map with the consolidated amounts of the period (see starkbank.fixed-investment.position)"
  ([params]
   (get-position @credentials params))

  ([params, user]
   (get-position user params)))
