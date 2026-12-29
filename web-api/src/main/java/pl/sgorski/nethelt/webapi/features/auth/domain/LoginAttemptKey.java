package pl.sgorski.nethelt.webapi.features.auth.domain;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HexFormat;

public record LoginAttemptKey(String email, String clientNetwork) {

  private static final int IPV6_NETWORK_BYTES = 8;

  public static LoginAttemptKey of(String email, String clientAddress) {
    return new LoginAttemptKey(email, toClientNetwork(clientAddress));
  }

  private static String toClientNetwork(String clientAddress) {
    try {
      // one IPv6 client usually has a whole /64 network
      if (InetAddress.ofLiteral(clientAddress) instanceof Inet6Address address) {
        var network = Arrays.copyOf(address.getAddress(), IPV6_NETWORK_BYTES);
        return HexFormat.of().formatHex(network);
      }
      return clientAddress;
    } catch (IllegalArgumentException ex) {
      return clientAddress;
    }
  }
}
