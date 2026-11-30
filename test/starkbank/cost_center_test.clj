(ns starkbank.cost-center-test
  (:use [clojure.test])
  (:require [clojure.string :as string]
            [starkbank.cost-center :as cost-center]
            [starkbank.utils.user :refer [set-project]]))

(set-project)

(def project-id (System/getenv "SANDBOX_ID"))

(def created-ids (atom []))

(defn- example-center []
  {:name (str "#sdk-test-" (subs (string/replace (str (java.util.UUID/randomUUID)) "-" "") 0 12))
   :self-approval false
   :users [{:id project-id :type "project" :permissions ["view" "request"]}]
   :rules [{:name "Default"
            :amount-trigger 1
            :approvals-required 1
            :eligibles [{:id project-id :type "project"}]}]
   :policy {:payment-types ["transfer" "brcode-payment"]
            :allowed-tax-ids ["20018183000180"]}})

(defn- create-center
  ([] (create-center (example-center)))
  ([params]
   (let [center (cost-center/create params)]
     (swap! created-ids conj (:id center))
     center)))

(defn- delete-created-centers [f]
  (reset! created-ids [])
  (try
    (f)
    (finally
      (doseq [id @created-ids]
        (try (cost-center/delete id) (catch Exception _ nil))))))

(use-fixtures :each delete-created-centers)

(deftest create-get-delete-centers
  (testing "create, get and delete centers, and get after delete fails"
    (def center (create-center))
    (is (not (nil? (:id center))))
    (is (= ["20.018.183/0001-80"] (:allowed-tax-ids (:policy center))))
    (is (= project-id (:id (first (:eligibles (first (:rules center)))))))
    (def fetched (cost-center/get (:id center) {:expand ["emailBoxes"]}))
    (is (= (:id center) (:id fetched)))
    (is (= (:name center) (:name fetched)))
    (def deleted (cost-center/delete (:id center)))
    (is (= (:id center) (:id deleted)))
    (is (thrown-with-msg? Exception #"invalidCostCenter" (cost-center/get (:id center))))))

(deftest create-center-without-policy
  (testing "create center with plain maps and no policy"
    (def center (create-center (dissoc (example-center) :policy)))
    (is (nil? (:policy center)))
    (is (false? (:self-approval center)))))

(deftest update-centers
  (testing "update name and policy, clear policy, replace users and rules"
    (def center (create-center))
    (def new-name (str (:name center) "-updated"))
    (def updated (cost-center/update (:id center) {:name new-name
                                                   :policy {:payment-types ["transfer" "boleto-payment"]}}))
    (is (= new-name (:name updated)))
    (is (= ["transfer" "boleto-payment"] (:payment-types (:policy updated))))
    (is (= [] (:allowed-tax-ids (:policy updated))))
    (is (= 1 (count (:rules updated))))
    (def cleared (cost-center/update (:id center) {:policy {:payment-types []
                                                            :allowed-tax-ids []
                                                            :allowed-pix-keys []
                                                            :allowed-accounts []}}))
    (is (= [] (:payment-types (:policy cleared))))
    (def example (example-center))
    (def replaced (cost-center/update (:id center) {:users (:users example) :rules (:rules example)}))
    (is (= project-id (:id (first (:users replaced)))))))

(deftest update-center-with-empty-params
  (testing "empty update is rejected by the API"
    (def center (create-center))
    (is (thrown-with-msg? Exception #"invalidJson" (cost-center/update (:id center) {})))))

(deftest create-center-with-invalid-name
  (testing "invalid name is rejected by the API"
    (is (thrown-with-msg? Exception #"invalidName" (create-center (assoc (example-center) :name "Invalid Name"))))))

(deftest create-center-with-duplicate-name
  (testing "duplicate name is rejected by the API"
    (def center (create-center))
    (is (thrown-with-msg? Exception #"invalidCostCenter" (create-center (assoc (example-center) :name (:name center)))))))

(deftest query-centers
  (testing "query centers by ids, limit and search"
    (def center (create-center))
    (is (= [(:id center)] (map :id (cost-center/query {:ids [(:id center)]}))))
    (def centers (take 200 (cost-center/query {:limit 5})))
    (is (< 0 (count centers) 6))
    (is (some #(= (:id center) (:id %)) (cost-center/query {:search (:name center)})))))

(deftest page-centers
  (testing "page centers with limit 2"
    (dotimes [_ 3] (create-center))
    (def first-page (cost-center/page {:limit 2}))
    (is (= 2 (count (:centers first-page))))
    (is (not (nil? (:cursor first-page))))
    (def first-ids (set (map :id (:centers first-page))))
    (def second-page (cost-center/page {:limit 2 :cursor (:cursor first-page)}))
    (is (empty? (filter first-ids (map :id (:centers second-page)))))))
