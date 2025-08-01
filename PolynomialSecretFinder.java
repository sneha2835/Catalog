import org.json.JSONObject;

import java.io.File;
import java.math.BigInteger;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

public class PolynomialSecretFinder {

    static class Point {
        final int x;
        final BigInteger y;
        Point(int x, BigInteger y) { this.x = x; this.y = y; }
    }

    public static void main(String[] args) throws Exception {
        String fn = args.length>0 ? args[0] : "input.json";
        File f = new File(fn);
        if (!f.exists()) {
            System.err.println("Error: File " + fn + " not found.");
            return;
        }

        JSONObject json = new JSONObject(new String(Files.readAllBytes(f.toPath())));
        JSONObject keys = json.optJSONObject("keys");
        if (keys == null) {
            System.err.println("Error: JSON must include a \"keys\" object with n,k.");
            return;
        }
        int n = keys.getInt("n");
        int k = keys.getInt("k");
        if (k < 1 || k > n) {
            System.err.println("Error: Invalid threshold k=" + k + " for n=" + n);
            return;
        }

        // parse & sort all shares by x
        List<Point> allShares = json.keySet().stream()
          .filter(s -> !"keys".equals(s))
          .map(Integer::parseInt)
          .sorted()
          .map(x -> {
            JSONObject o = json.getJSONObject(String.valueOf(x));
            BigInteger y = new BigInteger(o.getString("value"),
                                          Integer.parseInt(o.getString("base")));
            return new Point(x, y);
          })
          .collect(Collectors.toList());

        if (allShares.size() < k) {
            System.err.printf("Error: only %d shares provided, but k=%d needed.%n",
                              allShares.size(), k);
            return;
        }

        // pick the first k shares
        List<Point> share = allShares.subList(0, k);

        // Lagrange interpolation to compute f(0)
        BigInteger secret = BigInteger.ZERO;
        for (int i = 0; i < k; i++) {
            Point pi = share.get(i);

            // numerator = ∏_{j≠i} (0 - x_j)
            // denominator = ∏_{j≠i} (x_i - x_j)
            BigInteger num = BigInteger.ONE, den = BigInteger.ONE;
            for (int j = 0; j < k; j++) {
                if (j == i) continue;
                int xj = share.get(j).x;
                num = num.multiply(BigInteger.valueOf(-xj));
                den = den.multiply(BigInteger.valueOf(pi.x - xj));
            }

            // yi * (num / den)
            // (in a prime-mod scheme you’d do num.multiply(den.modInverse(p)).mod(p))
            secret = secret.add(pi.y.multiply(num).divide(den));
        }

        System.out.println("Constant term c (the secret) = " + secret);
    }
}
