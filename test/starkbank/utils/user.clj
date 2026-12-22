(ns starkbank.utils.user
  (:require [starkbank.settings :as stgs]
            [starkbank.user :refer [api-client organization project]]))


(def starkbank-project (project
                        "sandbox"
                        (System/getenv "SANDBOX_ID"); "9999999999999999"
                        (System/getenv "SANDBOX_PRIVATE_KEY"); "-----BEGIN EC PRIVATE KEY-----\nMHUCAQEEIUozJdDjfNVL9ulX1CmRW7a7TgmeaFsem7G5GzFAyky2HaAHBgUrgQQA\nCqFEA0IABJlS4omSpIcq/MC1a39wProUxPlpcsirelSHOzGmwKJ4ZtYHhW7bYr1Y\nxX4Ae2b2ff/v/GNgn3nSsJ73QaUgn7s=\n-----END EC PRIVATE KEY-----")
                        ))

(def starkbank-organization (organization
                             "sandbox"
                             (System/getenv "SANDBOX_ID"); "9999999999999999"
                             (System/getenv "SANDBOX_PRIVATE_KEY"); "-----BEGIN EC PRIVATE KEY-----\nMHUCAQEEIUozJdDjfNVL9ulX1CmRW7a7TgmeaFsem7G5GzFAyky2HaAHBgUrgQQA\nCqFEA0IABJlS4omSpIcq/MC1a39wProUxPlpcsirelSHOzGmwKJ4ZtYHhW7bYr1Y\nxX4Ae2b2ff/v/GNgn3nSsJ73QaUgn7s=\n-----END EC PRIVATE KEY-----")
                             ))

;; Delayed because the constructor rejects a missing key, and only the ApiClient tests need these variables.
(def starkbank-api-client (delay (api-client
                                  "sandbox"
                                  (System/getenv "SANDBOX_API_CLIENT_ID")
                                  (System/getenv "SANDBOX_API_CLIENT_PRIVATE_KEY"))))

(defn set-project []
  (stgs/user starkbank-project)
  )

(defn set-organization []
  (stgs/user starkbank-organization))
