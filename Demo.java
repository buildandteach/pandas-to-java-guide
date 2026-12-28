import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * BuildandTeach — Moving from Python pandas to Java (Java 17 / Java 21).
 * Compile & run:
 *   javac Demo.java && java Demo
 */
public class Demo {

    record Order(int id, String customer, String region, double amount, String status) {}
    record Customer(String name, String tier) {}
    record TaxRow(String customer, double amount, double tax) {}
    record EnrichedOrder(int id, String customer, String tier, double amount) {}

    public static void main(String[] args) throws IOException {
        Path here = Path.of(".");

        // 1. Read CSV & inspect
        List<Order> orders;
        try (var lines = Files.lines(here.resolve("orders.csv"))) {
            orders = lines.skip(1)
                    .filter(line -> !line.isBlank())
                    .map(Demo::parseOrder)
                    .toList();
        }

        List<Customer> customers;
        try (var lines = Files.lines(here.resolve("customers.csv"))) {
            customers = lines.skip(1)
                    .filter(line -> !line.isBlank())
                    .map(line -> {
                        String[] p = line.split(",", -1);
                        return new Customer(p[0], p[1]);
                    })
                    .toList();
        }

        System.out.println("=== 1. Inspect ===");
        System.out.println("Rows: " + orders.size());
        orders.stream().limit(3).forEach(System.out::println);

        // 2. Filter, select & derived column
        List<TaxRow> highValue = orders.stream()
                .filter(o -> o.amount() > 100 && "paid".equals(o.status()))
                .map(o -> new TaxRow(
                        o.customer(),
                        o.amount(),
                        Math.round(o.amount() * 8.0) / 100.0))
                .toList();

        System.out.println("\n=== 2. Filter + Select + Derived Column ===");
        highValue.forEach(System.out::println);

        // 3. Clean nulls (fillna & dropna equivalents)
        List<Order> cleanOrders = orders.stream()
                .map(o -> new Order(
                        o.id(),
                        o.customer(),
                        Optional.ofNullable(o.region()).orElse("Unknown"),
                        o.amount(),
                        o.status()))
                .toList();

        long nonNullRegionCount = orders.stream()
                .filter(o -> o.region() != null)
                .count();

        System.out.println("\n=== 3. Null Handling ===");
        System.out.println("Filled regions: " + cleanOrders.stream().map(Order::region).toList());
        System.out.println("Non-null row count: " + nonNullRegionCount);

        // 4. GroupBy & aggregations (single pass via summarizingDouble)
        Map<String, DoubleSummaryStatistics> byRegion = cleanOrders.stream()
                .filter(o -> "paid".equals(o.status()))
                .collect(Collectors.groupingBy(
                        Order::region,
                        Collectors.summarizingDouble(Order::amount)));

        System.out.println("\n=== 4. GroupBy + Aggregations ===");
        byRegion.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> {
                    DoubleSummaryStatistics s = e.getValue();
                    System.out.printf("%-8s count=%d  sum=%.2f  mean=%.2f%n",
                            e.getKey(), s.getCount(), s.getSum(), s.getAverage());
                });

        // 5. Multi-column sort (region ASC, amount DESC)
        List<Order> sorted = cleanOrders.stream()
                .sorted(Comparator.comparing(Order::region)
                        .thenComparing(Comparator.comparingDouble(Order::amount).reversed()))
                .toList();

        System.out.println("\n=== 5. Multi-Column Sort (top 4) ===");
        sorted.stream().limit(4).forEach(o ->
                System.out.printf("%d  %-8s  %.2f%n", o.id(), o.region(), o.amount()));

        // 6. Left join via O(1) Map lookup
        Map<String, String> tierByCustomer = customers.stream()
                .collect(Collectors.toMap(
                        Customer::name,
                        Customer::tier,
                        (existing, replacement) -> replacement));

        List<EnrichedOrder> joined = cleanOrders.stream()
                .map(o -> new EnrichedOrder(
                        o.id(),
                        o.customer(),
                        tierByCustomer.getOrDefault(o.customer(), "Standard"),
                        o.amount()))
                .toList();

        System.out.println("\n=== 6. Left Join ===");
        joined.forEach(System.out::println);
    }

    private static Order parseOrder(String line) {
        String[] p = line.split(",", -1);
        String region = p[2].isEmpty() ? null : p[2];
        return new Order(
                Integer.parseInt(p[0]),
                p[1],
                region,
                Double.parseDouble(p[3]),
                p[4]);
    }
}
