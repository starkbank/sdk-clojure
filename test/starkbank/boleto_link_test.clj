(ns starkbank.boleto-link-test
  (:use [clojure.test])
  (:require [starkbank.boleto-customer :as customer]
            [starkbank.boleto-link :as link]
            [starkbank.utils.rest :as rest]
            [starkbank.utils.user :refer [set-project]]))

(set-project)

(defn- customer-id []
  (:id (first (:content (customer/page {:limit 1})))))

(defn- error-code [f]
  (try
    (f)
    nil
    (catch clojure.lang.ExceptionInfo e
      (-> (ex-data e) :errors first :code))))

(deftest create-boleto-link
  (testing "create boleto link"
    (let [created (link/create (customer-id))]
      (is (re-matches #"[0-9a-f]{32}" (:id created)))
      (is (.endsWith (:url created) (str "/boletolink/" (:id created)))))))

(deftest create-boleto-link-twice
  (testing "same link for the same customer"
    (let [id (customer-id)
          first-link (link/create id)
          second-link (link/create id)]
      (is (= (:id first-link) (:id second-link)))
      (is (= (:url first-link) (:url second-link))))))

(deftest create-boleto-link-invalid-customer
  (testing "unknown customer"
    (is (= "invalidCustomer" (error-code #(link/create "0"))))))

(deftest create-boleto-link-invalid-email
  (testing "invalid email"
    (is (= "invalidEmail" (error-code #(link/create (customer-id) ["not-an-email"]))))))

(deftest create-boleto-link-body-without-emails
  (testing "no emails key when the caller gives none"
    (let [bodies (atom [])]
      (with-redefs [rest/post-raw (fn [_ _ body _ _ _]
                                    (swap! bodies conj body)
                                    {:content {:sharedlink {:id "a" :url "b"}}})]
        (link/create "123" nil {})
        (link/create "123" [] {})
        (link/create "123" ["tony@stark.com"] {}))
      (is (= [{:customer-id "123"}
              {:customer-id "123"}
              {:customer-id "123" :emails ["tony@stark.com"]}]
             @bodies)))))
