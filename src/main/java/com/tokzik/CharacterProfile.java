package com.tokzik;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;


final class CharacterProfile {
 private CharacterProfile() {}

 /** Local correlation only; never include the raw RuneScape account identifier. */
 static String bronzemanLink(long accountHash) {
  if (accountHash == -1L) { return null; }
  return digest("tokzik-bronzeman-v1:",accountHash);
 }
 static String digest(String prefix,long accountHash) {
  try {
   byte[] digest = MessageDigest.getInstance("SHA-256").digest(
     (prefix + accountHash).getBytes(StandardCharsets.UTF_8));
   StringBuilder link = new StringBuilder(64);
   for (byte b : digest) {
    link.append(Character.forDigit((b & 255) >>> 4, 16)).append(Character.forDigit(b & 15, 16));
   }
   return link.toString();
  } catch (NoSuchAlgorithmException e) { throw new IllegalStateException("SHA-256 unavailable", e); }
 }

}
