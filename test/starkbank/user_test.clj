(ns starkbank.user-test
  (:use [clojure.test])
  (:require [cheshire.core :as cheshire]
            [clj-http.client]
            [starkbank.balance]
            [starkbank.key]
            [starkbank.user]
            [starkbank.settings]))

(deftest set-test-project
  (testing "Set default user"
    (-> 
      (starkbank.user/project
        "sandbox"
        "6293779816382464"
        "-----BEGIN EC PRIVATE KEY-----\nMHQCAQEEIMYJ8sHNdOaDgmHqre26O2hByw1LDwMOgjuX67jiW6QYoAcGBSuBBAAK\noUQDQgAE8O6e/QoLFA51pIdOSJI/C34q7zPLo/f3GKCoJS1VYJBxpihqb1brcB4X\nNQfJu/7wSFc/Id/y1yPtHVMOFfRRQg==\n-----END EC PRIVATE KEY-----"
      )
     (starkbank.settings/user)))

(deftest get-test-organization
  (testing "Get organization user"
     (starkbank.user/organization
      "sandbox"
      "6293779816382464"
      "-----BEGIN EC PRIVATE KEY-----\nMHQCAQEEIMYJ8sHNdOaDgmHqre26O2hByw1LDwMOgjuX67jiW6QYoAcGBSuBBAAK\noUQDQgAE8O6e/QoLFA51pIdOSJI/C34q7zPLo/f3GKCoJS1VYJBxpihqb1brcB4X\nNQfJu/7wSFc/Id/y1yPtHVMOFfRRQg==\n-----END EC PRIVATE KEY-----"
      )))
)

(def ^:private private-key (:private-pem (starkbank.key/create)))

(defn- get-balance
  "Calls starkbank.balance/get with HTTP stubbed and returns the sent Access-Id and the balance."
  [& args]
  (let [access-id (atom nil)]
    (with-redefs [clj-http.client/get (fn [_ options]
                                        (reset! access-id (get-in options [:headers "Access-Id"]))
                                        {:status 200
                                         :body (cheshire/generate-string {:balances [{:amount 200}]})})]
      (let [amount (apply starkbank.balance/get args)]
        {:access-id @access-id :amount amount}))))

(defn- error-message [constructor environment pem]
  (try
    (constructor environment "5656565656565656" pem)
    nil
    (catch IllegalArgumentException e
      (ex-message e))))

(deftest api-client-access-id-without-workspace
  (testing "workspace-id omitted or nil"
    (is (= "api-client/5656565656565656"
           (:access-id (get-balance (starkbank.user/api-client "sandbox" "5656565656565656" private-key)))))
    (is (= "api-client/5656565656565656"
           (:access-id (get-balance (starkbank.user/api-client "sandbox" "5656565656565656" private-key nil)))))))

(deftest api-client-access-id-with-workspace
  (testing "workspace-id given"
    (is (= "api-client/5656565656565656/workspace/4848484848484848"
           (:access-id (get-balance (starkbank.user/api-client "sandbox" "5656565656565656" private-key "4848484848484848")))))))

(deftest api-client-replace-returns-new-api-client
  (testing "the copy uses the new workspace and the original is kept"
    (let [original (starkbank.user/api-client "sandbox" "5656565656565656" private-key "4848484848484848")
          replaced (starkbank.user/api-client-replace original "1212121212121212")]
      (is (= "api-client" (:type replaced)))
      (is (= "1212121212121212" (:workspace-id replaced)))
      (is (= "api-client/5656565656565656/workspace/1212121212121212" (:access-id (get-balance replaced))))
      (is (= "4848484848484848" (:workspace-id original)))
      (is (= "api-client/5656565656565656/workspace/4848484848484848" (:access-id (get-balance original)))))))

(deftest api-client-as-default-user
  (testing "a call without user is signed by the default api-client"
    (let [previous-user @starkbank.settings/credentials]
      (try
        (starkbank.settings/user (starkbank.user/api-client "sandbox" "5656565656565656" private-key))
        (is (= {:access-id "api-client/5656565656565656" :amount 200} (get-balance)))
        (finally
          (starkbank.settings/user previous-user))))))

(deftest api-client-invalid-credentials
  (testing "same error as organization for an invalid key or environment"
    (doseq [[environment pem] [["sandbox" "not a pem"] ["staging" private-key]]]
      (let [message (error-message starkbank.user/api-client environment pem)]
        (is (some? message))
        (is (= (error-message starkbank.user/organization environment pem) message))))))
