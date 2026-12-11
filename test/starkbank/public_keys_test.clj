(ns starkbank.public-keys-test
  "Offline suite for signature verification against every Stark Bank public key.
  core-clojure's fetch is stubbed with the /public-key replies in most tests, so key
  parsing and signature checks run for real with no credentials or network; a few
  tests run the real fetch with clj-http stubbed to cover what happens before a request."
  (:require [cheshire.core :as cheshire]
            [clj-http.client]
            [clojure.test :refer [deftest is testing]]
            [core-clojure.utils.request :as request]
            [starkbank.corporate-purchase :as corporate-purchase]
            [starkbank.event :as event])
  (:import (com.starkbank.ellipticcurve Ecdsa PrivateKey PublicKey)
           (java.security KeyPairGenerator)
           (java.security.spec ECGenParameterSpec)
           (java.util Base64)))

(def ^:private content "{\"event\": {\"id\": \"5656565656565656\"}}")


(defn- public-pem [private-key]
  (.toPem (.publicKey private-key)))

(defn- new-private-key
  "starkbank-ecdsa's toPem drops the leading zero of a coordinate (about 1 key in
  250), writing a PEM its own fromPem rejects; draw again so a test never lists one."
  []
  (let [candidate (PrivateKey.)]
    (if (try (PublicKey/fromPem (public-pem candidate)) (catch RuntimeException _ nil))
      candidate
      (recur))))

(defn- sign [private-key]
  (str (.toBase64 (Ecdsa/sign content private-key))))

(defn- pem-of [der]
  (str "-----BEGIN PUBLIC KEY-----\n"
       (.encodeToString (Base64/getMimeEncoder 64 (.getBytes "\n")) (byte-array der))
       "\n-----END PUBLIC KEY-----\n"))

(defn- generated-pem [algorithm spec]
  (let [generator (KeyPairGenerator/getInstance algorithm)]
    (if spec (.initialize generator spec) (.initialize generator 2048))
    (pem-of (.getEncoded (.getPublic (.generateKeyPair generator))))))

(def ^:private p256-pem (generated-pem "EC" (ECGenParameterSpec. "secp256r1")))

(def ^:private rsa-pem (generated-pem "RSA" nil))

(def ^:private ed25519-pem
  (pem-of (concat (map unchecked-byte [0x30 0x2a 0x30 0x05 0x06 0x03 0x2b 0x65 0x70 0x03 0x21 0x00])
                  (repeat 32 (unchecked-byte 7)))))

(def ^:private structurally-wrong-pem "-----BEGIN PUBLIC KEY-----\nAgEB\n-----END PUBLIC KEY-----\n")

(defn- entry [k]
  (if (instance? PrivateKey k) {:content (public-pem k)} {:content k}))

(defn- server
  "Returns the sent-queries atom, the served-keys atom and a core-clojure fetch
  stand-in that lists the served keys; a served PrivateKey is listed by its
  public PEM and anything else is listed as the entry's raw content."
  [private-keys]
  (let [sent (atom [])
        served (atom private-keys)]
    [sent served (fn [_host _sdk-version _user _method path _payload query & _]
                   (swap! sent conj [path query])
                   {:status 200
                    :content (cheshire/generate-string
                              {:publicKeys (mapv entry @served)})})]))

(def ^:private signature-error "Provided signature and content do not match Stark Bank public key")

(defn- parse-event
  "Only the SDK's own invalid-signature error counts as :rejected; any other
  failure, such as a broken fetch, must surface."
  [signature]
  (try
    (event/parse content signature {})
    (catch IllegalArgumentException e
      (if (= signature-error (ex-message e))
        :rejected
        (throw e)))))

(def ^:private project
  {:id "5656565656565656" :type "project" :environment "sandbox" :private-key (.toPem (PrivateKey.))})

(defn- failure-of [thunk]
  (try (thunk) nil (catch Exception e e)))

(defn- error-code [e]
  (-> e ex-data :errors first :code))

(deftest a-signature-from-the-second-key-is-accepted-after-one-fetch-of-ten-keys
  (let [signers [(new-private-key) (new-private-key)]
        [sent _ fetch] (server signers)]
    (with-redefs [request/fetch fetch]
      (is (= "5656565656565656" (:id (parse-event (sign (second signers))))))
      (is (= {:event {:id "5656565656565656"}}
             (corporate-purchase/parse content (sign (second signers)) {})))
      (is (= [["public-key" {:limit 10}] ["public-key" {:limit 10}]] @sent)))))

(deftest a-signature-from-no-listed-key-or-an-empty-list-is-rejected
  (doseq [listed [[] [(new-private-key) (new-private-key)]]]
    (let [[_ _ fetch] (server listed)]
      (with-redefs [request/fetch fetch]
        (is (= :rejected (parse-event (sign (new-private-key)))))))))

(deftest unreadable-and-non-secp256k1-keys-are-skipped
  (doseq [unusable ["not a pem" "" structurally-wrong-pem p256-pem rsa-pem ed25519-pem nil]]
    (let [signer (new-private-key)
          [_ _ fetch] (server [unusable signer])]
      (with-redefs [request/fetch fetch]
        (testing (pr-str unusable)
          (is (= "5656565656565656" (:id (parse-event (sign signer))))))))))

(deftest only-unusable-keys-is-an-invalid-signature
  (let [[_ _ fetch] (server ["not a pem" p256-pem rsa-pem structurally-wrong-pem])]
    (with-redefs [request/fetch fetch]
      (is (= :rejected (parse-event (sign (new-private-key))))))))

(def ^:private malformed-signatures
  ["" nil "not-base64!!" "AgEB" "MAQwADAA" "MAYCAQEGASo=" "MEUCIQA="])

(deftest a-malformed-signature-is-an-invalid-signature-without-a-fetch
  (doseq [malformed malformed-signatures
          parse [#(event/parse content % {}) #(corporate-purchase/parse content % {})]]
    (let [[sent _ fetch] (server [(new-private-key)])]
      (with-redefs [request/fetch fetch]
        (let [e (failure-of #(parse malformed))]
          (testing (pr-str malformed)
            (is (instance? IllegalArgumentException e))
            (is (= signature-error (ex-message e)))
            (is (empty? @sent))))))))

(deftest a-signature-with-r-and-s-out-of-range-is-rejected-after-one-fetch
  (let [[sent _ fetch] (server [(new-private-key)])]
    (with-redefs [request/fetch fetch]
      (is (= :rejected (parse-event "MAYCAQACAQA=")))
      (is (= 1 (count @sent))))))

(defn- answering [status content]
  (fn [& _] {:status status :content content}))

(deftest a-200-without-a-list-of-public-keys-is-a-typed-error-without-the-body
  (doseq [body ["{}" "{\"publicKeys\": null}" "SECRET-BODY-123" "{\"publicKeys\": ["]]
    (with-redefs [request/fetch (answering 200 body)]
      (let [e (failure-of #(event/parse content (sign (new-private-key)) {}))]
        (testing body
          (is (instance? clojure.lang.ExceptionInfo e))
          (is (= "unknownError" (error-code e)))
          (is (not (.contains (str (ex-message e) (-> e ex-data :errors first :message)) "SECRET-BODY")))
          (is (not= signature-error (ex-message e))))))))

(deftest a-transport-error-is-typed-and-never-an-invalid-signature
  (with-redefs [clj-http.client/get (fn [& _] (throw (java.net.ConnectException. "Connection refused")))]
    (let [e (failure-of #(event/parse content (sign (new-private-key)) project))]
      (is (instance? clojure.lang.ExceptionInfo e))
      (is (= "unknownError" (error-code e)))
      (is (not= signature-error (ex-message e))))))

(deftest a-failed-request-with-a-body-that-is-not-json-is-typed-without-the-body
  (with-redefs [clj-http.client/get (fn [& _] (throw (ex-info "clj-http failure" {:status 500 :body "<html>x</html>"})))]
    (let [e (failure-of #(event/parse content (sign (new-private-key)) project))]
      (is (= "unknownError" (error-code e)))
      (is (not (.contains (str (ex-message e) (-> e ex-data :errors first :message)) "html")))
      (is (nil? (ex-cause e))))))

(deftest a-failed-request-with-a-json-body-that-is-not-an-object-is-typed-without-the-body
  (doseq [status [400 500]
          body ["[]" "1"]]
    (with-redefs [clj-http.client/get (fn [& _] (throw (ex-info "clj-http failure" {:status status :body body})))]
      (let [e (failure-of #(event/parse content (sign (new-private-key)) project))]
        (testing (str status " " body)
          (is (instance? clojure.lang.ExceptionInfo e))
          (is (= "unknownError" (error-code e)))
          (is (= "The Stark Bank public-key request failed with a body that is not a JSON object"
                 (ex-message e)
                 (-> e ex-data :errors first :message)))
          (is (instance? ClassCastException (ex-cause e))))))))

(def ^:private invalid-users
  [[{:id "5656565656565656" :type "project" :private-key (.toPem (PrivateKey.))}
    "please set an environment"]
   [(assoc project :environment "staging")
    "environment must be either production or sandbox"]
   [(assoc project :private-key "not a pem")
    "private_key must be valid secp256k1 ECDSA string in pem format"]
   [(dissoc project :private-key)
    "private_key must be valid secp256k1 ECDSA string in pem format"]])

(deftest an-invalid-user-is-a-typed-core-message-without-any-http-request
  (doseq [[user message] invalid-users
          parse [#(event/parse content % user) #(corporate-purchase/parse content % user)]]
    (let [requests (atom 0)]
      (with-redefs [clj-http.client/request (fn [& _] (swap! requests inc) (throw (ex-info "no network" {})))
                    clj-http.client/get (fn [& _] (swap! requests inc) (throw (ex-info "no network" {})))]
        (let [e (failure-of #(parse (sign (new-private-key))))]
          (testing message
            (is (instance? clojure.lang.ExceptionInfo e))
            (is (= "unknownError" (error-code e)))
            (is (= message (ex-message e) (-> e ex-data :errors first :message)))
            (is (zero? @requests))))))))
