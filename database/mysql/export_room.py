"""Convert a consistent Room v4 snapshot to a MySQL 8 SQL file."""

import argparse
import json
import sqlite3
from contextlib import closing
from pathlib import Path


HERE = Path(__file__).resolve().parent
SCHEMA = HERE.parents[1] / "android/app/schemas/com.habittracker.app.data.db.AppDatabase/4.json"


def literal(column, value):
    if value is None:
        return "NULL"
    if isinstance(value, int):
        return str(value)
    if not isinstance(value, str):
        raise ValueError(f"Unexpected SQLite type in {column}")
    limit = {"id": 512, "habit_id": 512, "tracking_mode": 64}.get(column)
    if limit and len(value) > limit:
        raise ValueError(f"{column} exceeds MySQL limit of {limit} characters")
    # Hex literals preserve Unicode, quotes and newlines across SQL modes.
    return "CONVERT(X'" + value.encode("utf-8").hex() + "' USING utf8mb4)"


def export(db, output):
    db.execute("BEGIN")
    if db.execute("PRAGMA user_version").fetchone()[0] != 4:
        raise ValueError("Open the database in the Room v4 app before exporting")
    if db.execute("PRAGMA foreign_key_check").fetchone():
        raise ValueError("Source contains broken foreign keys")
    entities = json.loads(SCHEMA.read_text(encoding="utf-8"))["database"]["entities"]
    output.write((HERE / "schema.sql").read_text(encoding="utf-8"))
    output.write("\nSTART TRANSACTION;\n")
    for entity in entities:
        table = entity["tableName"]
        columns = [field["columnName"] for field in entity["fields"]]
        actual = {row[1] for row in db.execute(f"PRAGMA table_info(`{table}`)")}
        if set(columns) != actual:
            raise ValueError(f"Unexpected columns in {table}")
        names = ", ".join(f"`{name}`" for name in columns)
        count = 0
        for row in db.execute(f"SELECT {names} FROM `{table}`"):
            values = ", ".join(literal(key, val) for key, val in zip(columns, row))
            output.write(f"INSERT INTO `{table}` ({names}) VALUES ({values});\n")
            count += 1
        output.write(f"SELECT '{table}' AS table_name, {count} AS expected, "
                     f"COUNT(*) AS imported FROM `{table}`;\n")
    output.write("COMMIT;\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("snapshot", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    uri = args.snapshot.resolve().as_uri() + "?mode=ro"
    with closing(sqlite3.connect(uri, uri=True)) as db:
        with args.destination.open("x", encoding="utf-8") as output:
            try:
                export(db, output)
            except BaseException:
                output.close()
                args.destination.unlink()
                raise


if __name__ == "__main__":
    main()
