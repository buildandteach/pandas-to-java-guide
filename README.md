# Moving from Python pandas to Java

Code and data for the BuildandTeach video **Python pandas to Java: Complete DataFrame to Streams & Records Guide** and its three cheat-sheet Shorts.

There is no built-in DataFrame in the JDK. `demo.py` and `Demo.java` run the same six steps on the same two CSV files, so you can compare pandas with plain Java 17 or Java 21 side by side:

1. Read a CSV and inspect the rows
2. Filter rows, select columns, and add a derived `tax` column
3. Fill and drop missing `region` values
4. Group by `region` and compute count, sum, and mean
5. Sort by `region` ascending and `amount` descending
6. Left join orders to customers and fill missing tiers with `Standard`

## Files

| File | What it is |
| --- | --- |
| `demo.py` | The pandas version (verified on pandas 3.0.6) |
| `Demo.java` | The Java version: records, Streams, Collectors, Comparator, Optional, and a Map lookup join (verified on OpenJDK 21) |
| `orders.csv` | 8 orders. Order 103 has an empty `region`. |
| `customers.csv` | Customer tiers. `Zoe` is not listed, so the left join fills `Standard`. |

## Dataset

`orders.csv`

```csv
id,customer,region,amount,status
101,Maya,West,240.00,paid
102,Liam,East,85.00,paid
103,Noah,,310.00,paid
104,Maya,West,150.00,paid
105,Aria,East,420.00,refunded
106,Liam,East,195.00,paid
107,Zoe,North,60.00,paid
108,Aria,East,280.00,paid
```

`customers.csv`

```csv
name,tier
Maya,Pro
Liam,Starter
Noah,Enterprise
Aria,Pro
```

## Run it

Python (pandas 3):

```bash
pip install pandas
python demo.py
```

Java 17 or Java 21, from this folder so the CSV files are found:

```bash
javac Demo.java
java Demo
```

## pandas to Java map

| pandas | Java |
| --- | --- |
| `DataFrame` | `List` of `record` rows |
| `pd.read_csv(...)` | `Files.lines(...)`, skip the header, parse into a record |
| `df[condition]` | `stream().filter(...)` |
| `df.assign(tax=...)` plus a column slice | `.map(o -> new TaxRow(...))` |
| `df["region"].fillna("Unknown")` | `Optional.ofNullable(o.region()).orElse("Unknown")` |
| `df.dropna(subset=["region"])` | `stream().filter(o -> o.region() != null)` |
| `groupby("region")["amount"].agg(["count", "sum", "mean"])` | `Collectors.groupingBy(Order::region, Collectors.summarizingDouble(Order::amount))` |
| `sort_values(["region", "amount"], ascending=[True, False])` | `Comparator.comparing(Order::region).thenComparing(Comparator.comparingDouble(Order::amount).reversed())` |
| `merge(customers, how="left")` | `Collectors.toMap(...)` lookup map plus `Map.getOrDefault(...)` |

## Verified output

Both programs print the same numbers.

```text
=== 1. Inspect ===
Rows: 8

=== 2. Filter + Select + Derived Column ===
Maya  240.0  tax 19.2
Noah  310.0  tax 24.8
Maya  150.0  tax 12.0
Liam  195.0  tax 15.6
Aria  280.0  tax 22.4

=== 3. Null Handling ===
Filled regions: [West, East, Unknown, West, East, East, North, East]
Non-null row count: 7

=== 4. GroupBy + Aggregations ===
East     count=3  sum=560.00  mean=186.67
North    count=1  sum=60.00   mean=60.00
Unknown  count=1  sum=310.00  mean=310.00
West     count=2  sum=390.00  mean=195.00

=== 5. Multi-Column Sort (top 4) ===
105  East  420.00
108  East  280.00
106  East  195.00
102  East   85.00

=== 6. Left Join ===
101  Maya  Pro         240.0
102  Liam  Starter      85.0
103  Noah  Enterprise  310.0
104  Maya  Pro         150.0
105  Aria  Pro         420.0
106  Liam  Starter     195.0
107  Zoe   Standard     60.0
108  Aria  Pro         280.0
```

The printed layout differs slightly between pandas and Java (pandas shows a table, Java prints each record), but every value matches.

## Notes

- Java Streams are lazy and do not change the source list. Nothing runs until a terminal operation such as `toList()` or `collect()` runs.
- Always pass the third argument to `Collectors.toMap()`, the merge function. Without it, a duplicate key throws `IllegalStateException`.
- Tablesaw is a Java DataFrame library. Use it when you need dynamic schemas, ad-hoc exploration, or pivot tables in Java. For backend services and fixed-schema pipelines, records and Streams need no extra dependency.
