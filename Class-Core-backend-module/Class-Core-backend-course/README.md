# Course enrollment import

The course member import accepts a UTF-8 CSV upload. Each row's first column must contain a user's account; an optional first-row header named `account` is skipped. Additional columns are ignored. Accounts are matched to existing users, and the import reports rows that cannot be enrolled rather than creating user accounts.
