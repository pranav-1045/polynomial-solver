import org.json.JSONObject;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Solves for the constant term of a polynomial given a set of points from a JSON file.
 * Uses Lagrange Interpolation with BigDecimal for high precision.
 */
public class PolynomialConstantFinder {

    /**
     * A record to hold a 2D point (x, y) with a BigInteger for large y-values.
     */
    private record Point(int x, BigInteger y) {}

    /**
     * Calculates the constant term of the polynomial from a JSON string.
     *
     * @param jsonString The input string in JSON format.
     * @return The constant term of the polynomial (P(0)).
     */
    public static long findConstantTerm(String jsonString) {
        JSONObject json = new JSONObject(jsonString);
        int k = json.getJSONObject("keys").getInt("k");

        List<Point> allPoints = new ArrayList<>();
        for (String key : json.keySet()) {
            if ("keys".equals(key)) continue;

            int x = Integer.parseInt(key);
            JSONObject pointData = json.getJSONObject(key);
            int base = Integer.parseInt(pointData.getString("base"));
            String valueStr = pointData.getString("value");
            BigInteger y = new BigInteger(valueStr, base);

            allPoints.add(new Point(x, y));
        }

        allPoints.sort(Comparator.comparingInt(Point::x));
        
        if (allPoints.size() < k) {
            throw new IllegalArgumentException("JSON does not contain enough points for k=" + k);
        }
        
        List<Point> points = allPoints.subList(0, k);

        // Use BigDecimal for precision with large numbers
        BigDecimal constantTerm = BigDecimal.ZERO;
        for (int j = 0; j < k; j++) {
            BigDecimal y_j = new BigDecimal(points.get(j).y());
            BigDecimal x_j = BigDecimal.valueOf(points.get(j).x());
            
            BigDecimal lagrangeBasis = BigDecimal.ONE;
            for (int i = 0; i < k; i++) {
                if (i != j) {
                    BigDecimal x_i = BigDecimal.valueOf(points.get(i).x());
                    BigDecimal numerator = x_i.negate(); // -x_i
                    BigDecimal denominator = x_j.subtract(x_i); // x_j - x_i
                    
                    // Division requires a specified precision (scale) and rounding mode
                    lagrangeBasis = lagrangeBasis.multiply(numerator.divide(denominator, 100, RoundingMode.HALF_UP));
                }
            }
            constantTerm = constantTerm.add(y_j.multiply(lagrangeBasis));
        }

        // Round to the nearest whole number and convert to long
        return constantTerm.setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Error: Please provide the path to the JSON file.");
            return;
        }

        try {
            String filePath = args[0];
            String content = new String(Files.readAllBytes(Paths.get(filePath)));
            long constantC = findConstantTerm(content);
            System.out.println(constantC);
        } catch (Exception e) {
            System.err.println("An error occurred: " + e.getMessage());
        }
    }
}
