# SkillSwap — CS665 Check-in 2

This submission evolves the original two-table Android/SQLite database into a normalized four-table schema while retaining the same five students, eleven posts, and availability facts.

## Contents
- [Normalization report](Check-in2_CS665.md)
- [Runnable SQLite SQL](skillswap_checkin2.sql)
- [ER diagram](skillswap_ER_diagram.png)

## Running
```bash
sqlite3 skillswap.db < skillswap_checkin2.sql
```
The SQL script recreates the Check-in 2 tables, loads sample records, executes the five demonstration queries, and checks integrity. **It drops and recreates these tables**, so use a new or disposable database file.

After running, inspect the report's reflection and AI disclosure and update them with your own verification and troubleshooting notes before submission.
