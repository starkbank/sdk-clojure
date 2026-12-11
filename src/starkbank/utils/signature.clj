(ns starkbank.utils.signature
  (:require [starkbank.utils.parse :refer [json-to-map transform-keys-to-kebab]]
            [starkbank.utils.rest :refer [get-public-keys]])
  (:import [com.starkbank.ellipticcurve Ecdsa PublicKey Signature]
           [com.starkbank.ellipticcurve.utils ByteString]))


(defn- parse-key
  "The PublicKey a listed PEM holds, or nil when the library cannot use it."
  [pem]
  (when (string? pem)
    ;; starkbank-ecdsa signals an unreadable PEM (bad DER, other curve) with generic RuntimeExceptions.
    (try
      (PublicKey/fromPem pem)
      (catch RuntimeException _ nil))))

;; Same as parse-key: a malformed signature raises generic RuntimeExceptions.
(defn- decode-signature
  "The Signature a base-64 header holds, or nil when the library cannot read it."
  [signature]
  (when (string? signature)
    (try
      (Signature/fromBase64 (ByteString. (.getBytes signature)))
      (catch RuntimeException _ nil))))

(defn- verifies? [content stark-signature pem]
  (if-let [public-key (parse-key pem)]
    (Ecdsa/verify content stark-signature public-key)
    false))

(defn signed-by-stark?
  "Whether any public key the API lists right now verifies the signature.
  Keys are read one at a time, so a key that cannot be read is skipped."
  [content signature user]
  (if-let [stark-signature (decode-signature signature)]
    (boolean (some #(verifies? content stark-signature %) (get-public-keys user)))
    false))

(defn verify-signature
  [content signature user ]
  (if (signed-by-stark? content signature user)
    (:event (transform-keys-to-kebab (json-to-map content)))
    (throw (IllegalArgumentException. "Provided signature and content do not match Stark Bank public key")))
  )
