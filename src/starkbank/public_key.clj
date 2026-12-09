(ns starkbank.public-key
  "The PublicKey map contains a public key used by Stark Bank to sign its responses, such as webhook messages.
  Use it to verify that a message really came from Stark Bank. The most recent PublicKey is the one currently
  in use by the API; older ones can be used to verify older messages.

  ## Attributes (return-only):
    - `:content` [string]: PEM-encoded public key content. ex: \"-----BEGIN PUBLIC KEY-----\\nMFYwEAYHKoZIzj0CAQYFK4EEAAoDQgAE...\\n-----END PUBLIC KEY-----\"
    - `:created` [string]: creation datetime for the PublicKey. ex: \"2020-03-10T10:30:00+00:00\""
  (:require [starkbank.utils.rest :refer [get-raw]]
            [starkbank.settings :refer [credentials]]))

(defn- resource []
  "public-key")

(defn- fetch-page
  "get-page can't be used: core derives the list key from the resource name's last word (:keys),
  but this endpoint returns :public-keys."
  [params user]
  (let [query (cond-> {}
                (some? (:cursor params)) (assoc :cursor (:cursor params))
                (some? (:limit params)) (assoc :limit (:limit params)))
        content (:content (get-raw user (resource) query "" true))]
    {:cursor (:cursor content)
     :content (:public-keys content)}))

(defn page
  "Receive a list of up to 100 PublicKey maps, ordered by creation date from newest to oldest, and the cursor to the next page.
  Use this function instead of query if you want to manually page your requests.

  ## Options:
    - `:cursor` [string, default nil]: cursor returned on the previous page function call
    - `:limit` [integer, default nil]: maximum number of maps to be retrieved. It must be an integer between 1 and 100. ex: 50
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - map with :content and :cursor:
      - `:content`: list of PublicKey maps with updated attributes
      - `:cursor`: cursor string to retrieve the next page of PublicKey maps"
  ([]
   (fetch-page {} @credentials))

  ([params]
   (fetch-page params @credentials))

  ([params user]
   (fetch-page params user)))

(defn query
  "Receive a stream of PublicKey maps, ordered by creation date from newest to oldest.

  ## Options:
    - `:limit` [integer, default nil]: maximum number of maps to be retrieved. It must be an integer between 1 and 100. Unlimited if nil. ex: 1
    - `:user` [Project or Organization, default nil]: Project or Organization map returned from starkbank.user/project or starkbank.user/organization. Only necessary if starkbank.settings/user has not been set.

  ## Return:
    - stream of PublicKey maps with updated attributes"
  ([]
   (query {} @credentials))

  ([params]
   (query params @credentials))

  ([params user]
   (let [{:keys [cursor content]} (fetch-page params user)]
     (if (or (some? (:limit params)) (empty? cursor))
       content
       (lazy-cat content (query (assoc params :cursor cursor) user))))))
