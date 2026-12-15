(ns starkbank.boleto-customer-test
  (:use [clojure.test])
  (:require [starkbank.boleto :as boleto]
            [starkbank.boleto-customer :as customer]
            [starkbank.utils.tax-id :refer [random-cpf]]
            [starkbank.utils.user :refer [set-project]]))

(set-project)

(defn- boleto-for [tax-id]
  {:amount 50000
   :city "Sao Paulo"
   :district "Itaim Bibi"
   :name "Dumlocks von z'Blurbows"
   :state-code "SP"
   :street-line-1 "Rua do Dumlocks von z'Blurbows 200"
   :street-line-2 "ap 200"
   :tax-id tax-id
   :zip-code "00000-000"})

(defn- error-code [f]
  (try
    (f)
    nil
    (catch clojure.lang.ExceptionInfo e
      (-> (ex-data e) :errors first :code))))

(deftest query-boleto-customer
  (testing "query boleto customer by tax id"
    (let [tax-id (random-cpf)]
      (boleto/create [(boleto-for tax-id)])
      (let [customers (take 10 (customer/query {:tax-id tax-id :limit 10}))]
        (is (= 1 (count customers)))
        (is (= tax-id (:tax-id (first customers))))
        (is (not (empty? (:id (first customers)))))))))

(deftest page-boleto-customer
  (testing "page boleto customer following the cursor"
    (boleto/create (mapv (fn [_] (boleto-for (random-cpf))) (range 3)))
    (let [first-page (customer/page {:limit 2})
          second-page (customer/page {:limit 2 :cursor (:cursor first-page)})
          ids (map :id (concat (:content first-page) (:content second-page)))]
      (is (= 2 (count (:content first-page))))
      (is (= 2 (count (:content second-page))))
      (is (= 4 (count (set ids)))))))

(deftest get-boleto-customer
  (testing "get boleto customer"
    (let [listed (first (:content (customer/page {:limit 1})))
          fetched (customer/get (:id listed))]
      (is (= (:id listed) (:id fetched)))
      (is (= (:name listed) (:name fetched)))
      (is (= (:tax-id listed) (:tax-id fetched))))))

(deftest get-invalid-boleto-customer
  (testing "get unknown boleto customer"
    (is (= "invalidCustomer" (error-code #(customer/get "0"))))))
