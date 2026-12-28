"""BuildandTeach — Moving from Python pandas to Java (verified pandas 3.x side)."""
from pathlib import Path
import pandas as pd

HERE = Path(__file__).resolve().parent

# 1. Read CSV & inspect
df = pd.read_csv(HERE / "orders.csv")
customers = pd.read_csv(HERE / "customers.csv")
print("=== 1. Inspect ===")
print(f"Rows: {len(df)}")
print(df.head(3).to_string(index=False))

# 2. Filter, select & derived column
high_value = (
    df[(df["amount"] > 100) & (df["status"] == "paid")]
    .assign(tax=lambda d: (d["amount"] * 0.08).round(2))
    [["customer", "amount", "tax"]]
)
print("\n=== 2. Filter + Select + Derived Column ===")
print(high_value.to_string(index=False))

# 3. Clean nulls
df_clean = df.assign(region=df["region"].fillna("Unknown"))
df_non_null = df.dropna(subset=["region"])
print("\n=== 3. Null Handling ===")
print("Filled regions:", df_clean["region"].tolist())
print("Non-null row count:", len(df_non_null))

# 4. GroupBy & aggregations
by_region = (
    df_clean[df_clean["status"] == "paid"]
    .groupby("region")["amount"]
    .agg(["count", "sum", "mean"])
    .round(2)
)
print("\n=== 4. GroupBy + Aggregations ===")
print(by_region.to_string())

# 5. Multi-column sort
sorted_df = df_clean.sort_values(["region", "amount"], ascending=[True, False])
print("\n=== 5. Multi-Column Sort (top 4) ===")
print(sorted_df[["id", "region", "amount"]].head(4).to_string(index=False))

# 6. Left join with customers
joined = df_clean.merge(
    customers, left_on="customer", right_on="name", how="left"
).assign(tier=lambda d: d["tier"].fillna("Standard"))
print("\n=== 6. Left Join ===")
print(joined[["id", "customer", "tier", "amount"]].to_string(index=False))
