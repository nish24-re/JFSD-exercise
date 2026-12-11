# Stage 2 · MongoDB Exercises (CRUD, Aggregation, Indexing & Transactions)

This submission covers **all required Stage 2 MongoDB exercises** from the training repository:
1. **Collection, CRUD, and Array Operations** ([MongoDB_Practice_Guide.pdf](file:///D:/FSD/sist-springboot-28/sist-springboot-28/stage-02-mongodb/Practice/1%20Bank_Database_Collections/MongoDB_Practice_Guide.pdf) Units 1–3 & [00-crud-basics.md](file:///D:/FSD/sist-springboot-28/sist-springboot-28/stage-02-mongodb/docs/00-crud-basics.md))
2. **Bank Database Practice Exercises** ([MongoDB_Practice_Guide.pdf](file:///D:/FSD/sist-springboot-28/sist-springboot-28/stage-02-mongodb/Practice/1%20Bank_Database_Collections/MongoDB_Practice_Guide.pdf) Units 4–11: 31 CRUD queries, 8 Bank Aggregations, 2 Pipeline examples, 16 Indexing queries + 10 index types, Transactions, and 8 Cursor examples)
3. **Approval Workflow Lab Exercises E1–E15** ([practice.pdf](file:///D:/FSD/sist-springboot-28/sist-springboot-28/stage-02-mongodb/Practice/2%20Approval_Workflow_Collections/practice.pdf): Part A CRUD E1–E7, Part B Aggregation E8–E12, Part C Indexing E13–E14, Part D E15)

---

## 0. Setup & Importing the Sample Datasets

### Check MongoDB Connection
```bash
mongosh --eval "db.runCommand({ ping: 1 })"
```
Expected output: `{ ok: 1 }`.

### Dataset 1: Bank Database (`bank`)
From `stage-02-mongodb/Practice/1 Bank_Database_Collections/` (`README.txt`):
```bash
mongoimport --db bank --collection branches --file branches.json --jsonArray
mongoimport --db bank --collection customers --file customers.json --jsonArray
mongoimport --db bank --collection accounts --file accounts.json --jsonArray
mongoimport --db bank --collection transactions --file transactions.json --jsonArray
mongoimport --db bank --collection loans --file loans.json --jsonArray
```
- **Collections & counts:** `branches` (20), `customers` (25), `accounts` (25), `transactions` (30), `loans` (20).
- **Why `--jsonArray` and Extended JSON?** Each `.json` file is a JSON array (`[...]`) and uses `{"$date": "..."}` so `mongoimport` stores real BSON `Date` values instead of plain strings, enabling date-range queries (`$gte`, `$lt`).

### Dataset 2: Approval Workflow Database (`approval_workflow`)
From `stage-02-mongodb/Practice/2 Approval_Workflow_Collections/`:
```bash
mongoimport --db approval_workflow --collection users --file users.json --jsonArray
mongoimport --db approval_workflow --collection requests --file requests.json --jsonArray
mongoimport --db approval_workflow --collection audit_logs --file audit_logs.json --jsonArray
mongoimport --db approval_workflow --collection counters --file counters.json --jsonArray
mongoimport --db approval_workflow --collection workflow_config --file workflow_config.json --jsonArray
```
- **Collections & counts:** `users` (7), `requests` (13), `audit_logs` (61), `counters` (1), `workflow_config` (1).
- Extended JSON `{"$oid": "..."}` and `{"$date": "..."}` are automatically converted to BSON `ObjectId` and BSON `Date`.

---

## Part 1 · Database, Collection, Core CRUD & Array Operations

### 1.1 Creating and Renaming Collections & Fields

#### Create a regular collection
```js
db.createCollection("myCollection")
```
- **Explanation:** Explicitly creates an empty collection. (MongoDB also creates a collection automatically when you insert the first document.)

#### Create a capped collection (fixed size & max documents)
```js
db.createCollection("logs", {
  capped: true,
  size: 5000000,
  max: 5000,
  autoIndexId: true
})
```
- **Explanation:** A capped collection acts like a circular buffer up to `size` bytes (and optionally `max` documents). When full, the oldest documents are automatically overwritten.

#### Create a collection with `$jsonSchema` validation
```js
db.createCollection("userCollection", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["name", "age"],
      properties: {
        name: {
          bsonType: "string",
          description: "must be a string and is required"
        },
        age: {
          bsonType: "int",
          minimum: 0,
          description: "must be a positive integer and is required"
        }
      }
    }
  }
})
```
- **Explanation:** `$jsonSchema` rejects any insert or update that violates the required fields or BSON types (`string`, `int >= 0`).

#### Disable `_id` auto-index / Configure WiredTiger storage engine
```js
db.createCollection("myNoIdIndexCollection", { autoIndexId: false })
db.createCollection("compressedCollection", {
  storageEngine: { wiredTiger: { configString: "block_compressor=zlib" } }
})
```

#### Rename a collection and rename a field
```js
// Rename collection
db.adminCommand({
  renameCollection: "yourDatabaseName.oldCollectionName",
  to: "yourDatabaseName.newCollectionName"
})

// Rename a field in all documents
db.yourCollectionName.updateMany(
  {},
  { $rename: { "oldFieldName": "newFieldName" } }
)
```

---

### 1.2 Core CRUD Operations (`inventory` example)

#### Insert (`insertOne` & `insertMany`)
```js
db.inventory.insertOne({
  item: "canvas",
  qty: 100,
  tags: ["cotton"],
  size: { h: 28, w: 35.5, uom: "cm" }
})

db.inventory.insertMany([
  { item: "journal", qty: 25, tags: ["blank", "red"], size: { h: 14, w: 21, uom: "cm" } },
  { item: "mat", qty: 85, tags: ["gray"], size: { h: 27.9, w: 35.5, uom: "cm" } },
  { item: "mousepad", qty: 25, tags: ["gel", "blue"], size: { h: 19, w: 22.85, uom: "cm" } }
])
```
- **Expected Output (`insertOne`):** `{ acknowledged: true, insertedId: ObjectId('...') }`.

#### Read (`find`, Comparison & Logical Operators)
```js
db.inventory.find({ item: "canvas" })
db.inventory.find({ status: "D" })
db.inventory.find({ qty: { $eq: 20 } })
db.inventory.find({ status: { $in: ["A", "D"] } })
db.inventory.find({ quantity: { $nin: [5, 15] } }, { _id: 0 })
db.inventory.find({ quantity: { $gt: 20 } })
db.inventory.find({ quantity: { $gte: 20 } })
db.inventory.find({ quantity: { $lt: 20 } })
db.inventory.find({ quantity: { $lte: 20 } })
db.inventory.find({ quantity: { $ne: 20 } })

// Logical AND / OR / NOT / NOR / $exists
db.inventory.find({ status: "A", qty: { $lt: 30 } })
db.inventory.find({ $or: [{ status: "A" }, { qty: { $lt: 30 } }] })
db.inventory.find({ status: "A", $or: [{ qty: { $lt: 30 } }, { item: /^p/ }] })
db.inventory.find({ price: { $exists: true, $not: { $gt: 1.99 } } })
db.inventory.find({ $nor: [{ price: 1.99 }, { sale: true }] })
db.spices.find({ saffron: { $exists: true } })
```

#### Update (`updateOne`, `updateMany`, `$set`, `$currentDate`, `$unset`)
```js
db.inventory.updateOne(
  { item: "paper" },
  { $set: { "size.uom": "cm", status: "P" }, $currentDate: { lastModified: true } }
)

db.inventory.updateMany(
  { qty: { $lt: 50 } },
  { $set: { "size.uom": "in", status: "P" }, $currentDate: { lastModified: true } }
)

// Remove specific fields from a document
db.users.updateOne(
  { name: "Jane Smith" },
  { $unset: { age: "", email: "" } }
)
```

#### Delete & Drop (`deleteOne`, `deleteMany`, `drop`, `dropDatabase`)
```js
db.inventory.deleteMany({ status: "A" })
db.inventory.deleteOne({ status: "D" })
db.myCollection.deleteOne({ name: "John Doe" })
db.myCollection.drop()       // Drops the collection and its indexes
// use myDatabase
// db.dropDatabase()         // Drops the entire current database
```

---

### 1.3 Working with Arrays
```js
// Match arrays containing ALL specified elements (any order)
db.inventory.find({ tags: { $all: ["appliance", "school", "book"] } })

// Match arrays where ONE element satisfies ALL conditions
db.survey.find({ results: { $elemMatch: { product: "xyz", score: { $gte: 8 } } } })

// Match arrays with exact length
db.collection.find({ field: { $size: 2 } })

// Add one element / multiple elements
db.users.updateOne({ _id: 1 }, { $push: { hobbies: "cooking" } })
db.users.updateOne({ _id: 1 }, { $push: { hobbies: { $each: ["swimming", "painting"] } } })

// Update element at index 1
db.users.updateOne({ _id: 1 }, { $set: { "hobbies.1": "hiking" } })

// Remove element by value
db.users.updateOne({ _id: 1 }, { $pull: { hobbies: "hiking" } })

// Remove element at a specific index (unset to null, then pull null)
db.users.updateOne({ _id: 1 }, { $unset: { "hobbies.1": "" } })
db.users.updateOne({ _id: 1 }, { $pull: { hobbies: null } })

// Positional $ operator: update the matched array element
// Sample doc: { _id: 1, name: "Alice", grades: [{ subject: "Math", score: 85 }, { subject: "English", score: 90 }] }
db.users.updateOne(
  { _id: 1, "grades.subject": "Math" },
  { $set: { "grades.$.score": 95 } }
)
```
- **Explanation:** The positional `$` operator acts as a placeholder for the first array element that matched the filter (`"grades.subject": "Math"`), updating only Math's score to `95` without touching English.

---

## Part 2 · Bank Database Exercises (`bank`)

### 2.1 Bank Database ER Relationships Summary
- `branches` (1) → `accounts` (Many): `accounts.branch_id` references `branches._id`
- `branches` (1) → `customers` (Many, optional): `customers.branch_id` references `branches._id`
- `customers` (1) → `accounts` (Many): `accounts.customer_id` references `customers._id`
- `accounts` (1) → `transactions` (Many): `transactions.account_id` references `accounts._id`
- `customers` (1) → `loans` (Many): `loans.customer_id` references `customers._id`

---

### 2.2 Bank Database — CRUD Practice (Questions 1–31)

> **Note for imported dataset:** The imported `branches.json`, `customers.json`, `accounts.json`, `transactions.json`, and `loans.json` already contain IDs `1..20` / `1..25` / `1..30`. If testing inserts against the pre-imported `bank` database, use a fresh `_id` (e.g., `"branch_id_21"`, `"customer_id_26"`, `"account_id_26"`, `"transaction_id_31"`, `"loan_id_21"`), or run Q1–Q31 on a fresh practice database as shown in `MongoDB_Practice_Guide.pdf`. Below are the exact queries from the guide along with verified outputs against the sample dataset.

#### A. Branches Collection (Q1–Q6)

**Q1. Insert a new bank branch.**
```js
db.branches.insertOne({
  _id: "branch_id_2",
  branch_name: "Anna Nagar Branch",
  branch_code: "AN002",
  address: {
    street: "45 Second Avenue",
    city: "Chennai",
    state: "Tamil Nadu",
    postal_code: "600040",
    country: "India"
  },
  location: {
    type: "Point",
    coordinates: [80.2090, 13.0850]
  },
  manager: "Ravi Kumar"
})
```
- **Expected Output:** `{ acknowledged: true, insertedId: "branch_id_2" }`. *(Use `"branch_id_21"` if `branch_id_2` already exists from `branches.json`.)*

**Q2. Display all branches located in Chennai.**
```js
db.branches.find({ "address.city": "Chennai" })
```
- **Explanation:** Uses dot notation inside quotes (`"address.city"`) to match a nested field.
- **Expected Output (on `branches.json`):** Returns `branch_id_1` (`Chennai Main Branch`, code `BR001`, manager `Alice Smith`).

**Q3. Find a branch using its unique branch code.**
```js
db.branches.findOne({ branch_code: "AN002" })
```
- **Expected Output:** Returns the matching branch document (`null` if not present). On `branches.json`, `{ branch_code: "BR001" }` returns `Chennai Main Branch`.

**Q4. Change the manager of a particular branch.**
```js
db.branches.updateOne(
  { branch_code: "AN002" },
  { $set: { manager: "Priya Raman" } }
)
```
- **Expected Output:** `{ acknowledged: true, matchedCount: 1, modifiedCount: 1 }`.

**Q5. Update the postal code of a branch.**
```js
db.branches.updateOne(
  { _id: "branch_id_2" },
  { $set: { "address.postal_code": "600041" } }
)
```
- **Expected Output:** Updates only `address.postal_code` without overwriting `street`, `city`, `state`, or `country`.

**Q6. Delete a branch using its branch code.**
```js
db.branches.deleteOne({ branch_code: "AN002" })
```
- **Expected Output:** `{ acknowledged: true, deletedCount: 1 }`.
- **Important Note:** Always verify no `customers` or `accounts` still reference this branch before deleting, since MongoDB does not enforce foreign-key constraints automatically.

---

#### B. Customers Collection (Q7–Q13)

**Q7. Insert a new customer.**
```js
db.customers.insertOne({
  _id: "customer_id_2",
  name: "Anita Sharma",
  email: "anita.sharma@example.com",
  phone: "9876543210",
  address: {
    street: "12 Lake View Road",
    city: "Chennai",
    state: "Tamil Nadu",
    postal_code: "600028",
    country: "India"
  },
  date_of_birth: ISODate("1998-06-15T00:00:00Z"),
  branch_id: "branch_id_2"
})
```
- **Expected Output:** `{ acknowledged: true, insertedId: "customer_id_2" }`. *(Use `"customer_id_26"` if running on pre-loaded `customers.json`.)*

**Q8. Find all customers belonging to a particular branch.**
```js
db.customers.find({ branch_id: "branch_id_2" })
```

**Q9. Find customers whose names start with `'A'`.**
```js
db.customers.find({ name: { $regex: "^A", $options: "i" } })
```
- **Explanation:** `^A` anchors the regex to the beginning of the string, and `$options: "i"` makes it case-insensitive.
- **Expected Output (on `customers.json`):** 5 customers: `Aarav Sharma`, `Ananya Iyer`, `Arjun Kumar`, `Aditya Menon`, `Aditi Bose`.

**Q10. Find customers from Chennai and display only `name`, `email` and `phone`.**
```js
db.customers.find(
  { "address.city": "Chennai" },
  { _id: 0, name: 1, email: 1, phone: 1 }
)
```
- **Expected Output (on `customers.json`):**
```json
[
  { "name": "Aarav Sharma", "email": "aaravsharma1@example.com", "phone": "9137246891" },
  { "name": "Harish Babu", "email": "harishbabu21@example.com", "phone": "9882184711" }
]
```

**Q11. Update a customer's phone number and email.**
```js
db.customers.updateOne(
  { _id: "customer_id_2" },
  { $set: { phone: "9123456780", email: "anita.s@example.com" } }
)
```

**Q12. Add a preferred branch reference to a customer.**
```js
db.customers.updateOne(
  { _id: "customer_id_2" },
  { $set: { branch_id: "branch_id_1" } }
)
```

**Q13. Delete a customer by email.**
```js
db.customers.deleteOne({ email: "anita.s@example.com" })
```

---

#### C. Accounts Collection (Q14–Q19)

**Q14. Open a savings account for a customer.**
```js
db.accounts.insertOne({
  _id: "account_id_2",
  customer_id: "customer_id_2",
  branch_id: "branch_id_2",
  account_type: "Savings",
  balance: 25000.00,
  created_at: ISODate("2026-12-01T09:00:00Z")
})
```

**Q15. Find all accounts belonging to a customer.**
```js
db.accounts.find({ customer_id: "customer_id_2" })
```

**Q16. Find savings accounts with a balance greater than 10,000.**
```js
db.accounts.find({ account_type: "Savings", balance: { $gt: 10000 } })
```
- **Expected Output (on `accounts.json`):** 5 savings accounts (e.g., `account_id_1` balance `10413.37`, `account_id_6` `49980.22`, etc.).

**Q17. Increase an account balance by 2,000.**
```js
db.accounts.updateOne(
  { _id: "account_id_2" },
  { $inc: { balance: 2000 } }
)
```
- **Explanation:** `$inc` atomically adds `2000` to the existing numeric `balance` without needing to read the old value first.

**Q18. Change an account type.**
```js
db.accounts.updateOne(
  { _id: "account_id_2" },
  { $set: { account_type: "Current" } }
)
```

**Q19. Delete a particular account.**
```js
db.accounts.deleteOne({ _id: "account_id_2" })
```
*(In real banking apps, accounts are marked closed/archived to preserve audit trails rather than hard-deleted.)*

---

#### D. Transactions Collection (Q20–Q25)

**Q20. Insert a deposit transaction.**
```js
db.transactions.insertOne({
  _id: "transaction_id_2",
  account_id: "account_id_2",
  transaction_type: "Deposit",
  amount: 5000.00,
  timestamp: ISODate("2026-12-01T09:30:00Z"),
  description: "Cash deposit"
})
```

**Q21. Find all transactions for a particular account.**
```js
db.transactions.find({ account_id: "account_id_2" })
```

**Q22. Find withdrawals greater than 5,000.**
```js
db.transactions.find({
  transaction_type: "Withdrawal",
  amount: { $gt: 5000 }
})
```
- **Expected Output (on `transactions.json`):** 7 transactions (`transaction_id_5`: 9486.25, `transaction_id_8`: 15028.0, `transaction_id_11`: 20569.75, `transaction_id_17`: 7653.25, `transaction_id_20`: 13195.0, `transaction_id_23`: 18736.75, `transaction_id_29`: 5820.25).

**Q23. Find transactions between two dates.**
```js
db.transactions.find({
  timestamp: {
    $gte: ISODate("2026-11-01T00:00:00Z"),
    $lt: ISODate("2026-12-01T00:00:00Z")
  }
})
```

**Q24. Correct the description of a transaction.**
```js
db.transactions.updateOne(
  { _id: "transaction_id_2" },
  { $set: { description: "Branch cash deposit" } }
)
```

**Q25. Delete a transaction by its transaction ID (for practice only).**
```js
db.transactions.deleteOne({ _id: "transaction_id_2" })
```

---

#### E. Loans Collection (Q26–Q31)

**Q26. Create a personal loan for a customer.**
```js
db.loans.insertOne({
  _id: "loan_id_2",
  customer_id: "customer_id_2",
  loan_type: "Personal",
  amount: 150000.00,
  interest_rate: 9.5,
  start_date: ISODate("2026-12-01T00:00:00Z"),
  end_date: ISODate("2029-12-01T00:00:00Z"),
  status: "Active"
})
```

**Q27. Find all active loans.**
```js
db.loans.find({ status: "Active" })
```
- **Expected Output (on `loans.json`):** 12 active loan documents.

**Q28. Find loans above 100,000.**
```js
db.loans.find({ amount: { $gt: 100000 } })
```
- **Expected Output (on `loans.json`):** 18 loan documents.

**Q29. Update the status of a loan to `Closed`.**
```js
db.loans.updateOne(
  { _id: "loan_id_2" },
  { $set: { status: "Closed" } }
)
```

**Q30. Increase the interest rate of a loan by 0.5.**
```js
db.loans.updateOne(
  { _id: "loan_id_2" },
  { $inc: { interest_rate: 0.5 } }
)
```

**Q31. Delete a loan record by ID (for practice only).**
```js
db.loans.deleteOne({ _id: "loan_id_2" })
```

---

### 2.3 Bank Database — Aggregation Queries (Unit 6: Q1–Q8)

**1. Find the total number of accounts in each branch**
```js
db.accounts.aggregate([
  {
    $group: {
      _id: "$branch_id",
      total_accounts: { $sum: 1 }
    }
  },
  {
    $lookup: {
      from: "branches",
      localField: "_id",
      foreignField: "_id",
      as: "branch_details"
    }
  },
  { $unwind: "$branch_details" },
  {
    $project: {
      branch_name: "$branch_details.branch_name",
      total_accounts: 1
    }
  }
])
```
- **Explanation:** `$group` counts accounts per `branch_id`; `$lookup` joins the `branches` collection to fetch `branch_name`; `$unwind` flattens the 1-element array produced by `$lookup`; `$project` formats the final fields.
- **Sample Expected Output (on `accounts.json`):** `Chennai Main Branch`: 2 accounts, `Kochi Central Branch`: 1 account, `Thiruvananthapuram Main Branch`: 1 account, etc.

**2. Find the average balance of all accounts per branch**
```js
db.accounts.aggregate([
  {
    $group: {
      _id: "$branch_id",
      average_balance: { $avg: "$balance" }
    }
  },
  {
    $lookup: {
      from: "branches",
      localField: "_id",
      foreignField: "_id",
      as: "branch_details"
    }
  },
  { $unwind: "$branch_details" },
  {
    $project: {
      branch_name: "$branch_details.branch_name",
      average_balance: 1
    }
  }
])
```
- **Sample Expected Output (on `accounts.json`):** `Chennai Main Branch`: `89547.07`, `Kochi Central Branch`: `81633.7`, `Mumbai Central Branch`: `97460.44`, etc.

**3. Find the total transaction amount for each account**
```js
db.transactions.aggregate([
  {
    $group: {
      _id: "$account_id",
      total_transaction_amount: { $sum: "$amount" }
    }
  },
  {
    $lookup: {
      from: "accounts",
      localField: "_id",
      foreignField: "_id",
      as: "account_details"
    }
  },
  { $unwind: "$account_details" },
  {
    $project: {
      account_type: "$account_details.account_type",
      total_transaction_amount: 1
    }
  }
])
```

**4. Find the total loan amount for each customer**
```js
db.loans.aggregate([
  {
    $group: {
      _id: "$customer_id",
      total_loan_amount: { $sum: "$amount" }
    }
  },
  {
    $lookup: {
      from: "customers",
      localField: "_id",
      foreignField: "_id",
      as: "customer_details"
    }
  },
  { $unwind: "$customer_details" },
  {
    $project: {
      customer_name: "$customer_details.name",
      total_loan_amount: 1
    }
  }
])
```

**5. Find all transactions within a specific date range**
```js
db.transactions.aggregate([
  {
    $match: {
      timestamp: {
        $gte: ISODate("2023-01-01T00:00:00Z"),
        $lte: ISODate("2023-02-01T23:59:59Z")
      }
    }
  },
  {
    $lookup: {
      from: "accounts",
      localField: "account_id",
      foreignField: "_id",
      as: "account_details"
    }
  },
  { $unwind: "$account_details" },
  {
    $project: {
      account_type: "$account_details.account_type",
      amount: 1,
      transaction_type: 1,
      timestamp: 1
    }
  }
])
```
- **Explanation:** Putting `$match` first filters documents early (and allows an index on `timestamp` to be used) before `$lookup` runs.

**6. Find the total number of customers per branch**
```js
db.customers.aggregate([
  {
    $group: {
      _id: "$branch_id",
      total_customers: { $sum: 1 }
    }
  },
  {
    $lookup: {
      from: "branches",
      localField: "_id",
      foreignField: "_id",
      as: "branch_details"
    }
  },
  { $unwind: "$branch_details" },
  {
    $project: {
      branch_name: "$branch_details.branch_name",
      total_customers: 1
    }
  }
])
```

**7. Find the highest balance among all accounts**
```js
db.accounts.aggregate([
  { $sort: { balance: -1 } },
  { $limit: 1 },
  {
    $lookup: {
      from: "customers",
      localField: "customer_id",
      foreignField: "_id",
      as: "customer_details"
    }
  },
  { $unwind: "$customer_details" },
  {
    $project: {
      customer_name: "$customer_details.name",
      balance: 1
    }
  }
])
```
- **Expected Output (on `accounts.json`):** `{ _id: "account_id_22", balance: 176594.14, customer_name: "Divya Mohan" }`.

**8. Customer with the highest balance per branch**
```js
db.accounts.aggregate([
  { $sort: { balance: -1 } },
  {
    $group: {
      _id: "$branch_id",
      highest_balance_account: { $first: "$$ROOT" }
    }
  },
  {
    $lookup: {
      from: "customers",
      localField: "highest_balance_account.customer_id",
      foreignField: "_id",
      as: "customer_details"
    }
  },
  { $unwind: "$customer_details" },
  {
    $lookup: {
      from: "branches",
      localField: "_id",
      foreignField: "_id",
      as: "branch_details"
    }
  },
  { $unwind: "$branch_details" },
  {
    $project: {
      branch_name: "$branch_details.branch_name",
      customer_name: "$customer_details.name",
      email: "$customer_details.email",
      phone: "$customer_details.phone",
      highest_balance: "$highest_balance_account.balance"
    }
  }
])
```
- **Explanation:** Sorting descending *before* `$group` guarantees that `$first: "$$ROOT"` captures the highest-balance account document in each branch group.

---

### 2.4 Aggregation Pipeline Examples (Unit 7: `orders` & `products`)

**Example 1: Total amount spent per customer (paginated)**
```js
db.orders.aggregate([
  { $match: { status: "completed" } },
  {
    $lookup: {
      from: "products",
      localField: "productId",
      foreignField: "_id",
      as: "productDetails"
    }
  },
  { $unwind: "$productDetails" },
  {
    $group: {
      _id: "$customerId",
      totalAmountSpent: { $sum: "$amount" },
      products: {
        $push: {
          productId: "$productId",
          productName: "$productDetails.name",
          productPrice: "$productDetails.price",
          amount: "$amount"
        }
      }
    }
  },
  { $sort: { totalAmountSpent: -1 } },
  { $skip: 1 },
  { $limit: 1 },
  {
    $project: {
      _id: 0,
      customerId: "$_id",
      totalAmountSpent: 1,
      products: 1
    }
  }
])
```

**Example 2: Spending statistics per customer (`$sum`, `$avg`, `$max`, `$min`, `$count`)**
```js
db.orders.aggregate([
  { $match: { status: "completed" } },
  {
    $lookup: {
      from: "products",
      localField: "productId",
      foreignField: "_id",
      as: "productDetails"
    }
  },
  { $unwind: "$productDetails" },
  {
    $group: {
      _id: "$customerId",
      totalAmountSpent: { $sum: "$amount" },
      averageAmountSpent: { $avg: "$amount" },
      maxAmountSpent: { $max: "$amount" },
      minAmountSpent: { $min: "$amount" },
      totalOrders: { $count: {} },
      products: {
        $push: {
          productId: "$productId",
          productName: "$productDetails.name",
          productPrice: "$productDetails.price",
          amount: "$amount"
        }
      }
    }
  },
  { $sort: { totalAmountSpent: -1 } },
  { $skip: 1 },
  { $limit: 2 },
  {
    $project: {
      _id: 0,
      customerId: "$_id",
      totalAmountSpent: 1,
      averageAmountSpent: 1,
      maxAmountSpent: 1,
      minAmountSpent: 1,
      totalOrders: 1,
      products: 1
    }
  }
])
```

---

### 2.5 Indexing Types & Bank Database Indexing Practice (Units 8 & 11)

#### All 10 MongoDB Index Types Covered in the Guide
1. **Single Field Index:** `db.customers.createIndex({ email: 1 })`
2. **Compound Index:** `db.customers.createIndex({ branch_id: 1, name: 1 })`
3. **Multikey Index (arrays):** `db.accounts.createIndex({ tags: 1 })`
4. **Text Index:** `db.customers.createIndex({ name: "text", email: "text" })`
5. **Geospatial Index (`2dsphere`):** `db.branches.createIndex({ location: "2dsphere" })`
6. **Hashed Index (sharding / equality):** `db.customers.createIndex({ customer_id: "hashed" })`
7. **Wildcard Index (dynamic schemas):** `db.collection.createIndex({ "$**": 1 })` or `db.collection.createIndex({ "attributes.$**": 1 })`
8. **TTL Index (auto-expiry):** `db.sessions.createIndex({ createdAt: 1 }, { expireAfterSeconds: 86400 })`
9. **Partial Index (`partialFilterExpression`):** `db.users.createIndex({ lastLogin: 1 }, { partialFilterExpression: { status: "active" } })`
10. **Sparse Index (skips missing/null):** `db.users.createIndex({ phoneNumber: 1 }, { sparse: true })`

#### Bank Database Indexing Practice (Questions 1–16)
```js
// A. Single-Field Index
// 1. Ascending index on customer email
db.customers.createIndex({ email: 1 })

// 2. Descending index on account balance
db.accounts.createIndex({ balance: -1 })

// B. Unique Index
// 3. Unique branch_code
db.branches.createIndex({ branch_code: 1 }, { unique: true })

// 4. Unique customer email
db.customers.createIndex({ email: 1 }, { unique: true })

// C. Compound Index
// 5. Search customers by branch and name
db.customers.createIndex({ branch_id: 1, name: 1 })

// 6. Retrieve an account's transactions in newest-first date order
db.transactions.createIndex({ account_id: 1, timestamp: -1 })

// 7. Find accounts by branch and account type
db.accounts.createIndex({ branch_id: 1, account_type: 1 })

// D. Multikey and Geospatial Indexes
// 8. Geospatial index on branch location (GeoJSON [longitude, latitude])
db.branches.createIndex({ location: "2dsphere" })

// 9. Find branches within 5 km of a coordinate
db.branches.find({
  location: {
    $near: {
      $geometry: { type: "Point", coordinates: [80.2090, 13.0850] },
      $maxDistance: 5000
    }
  }
})

// 10. Multikey index on tags array (optional extension)
db.accounts.createIndex({ tags: 1 })

// E. Text Index
// 11. Text index on customer names
db.customers.createIndex({ name: "text" })

// 12. Search customer names using $text
db.customers.find({ $text: { $search: "Anita" } })

// F. Index Inspection and Removal
// 13. List all indexes on transactions
db.transactions.getIndexes()

// 14. Explain query plan for finding transactions by account
db.transactions.find({ account_id: "account_id_2" }).explain("executionStats")

// 15. Drop a named index
db.transactions.dropIndex("account_id_1_timestamp_-1")

// 16. Drop all indexes except _id_
db.transactions.dropIndexes()
```

#### Suggested Index Set for Bank Database
| Collection | Index | Purpose |
|---|---|---|
| `branches` | `{ branch_code: 1 }`, `{ unique: true }` | Branch lookup; prevent duplicate codes |
| `branches` | `{ location: "2dsphere" }` | Nearby branch geospatial queries |
| `customers` | `{ email: 1 }`, `{ unique: true }` | Customer lookup; prevent duplicate emails |
| `customers` | `{ branch_id: 1, name: 1 }` | List/search customers by branch and name |
| `accounts` | `{ customer_id: 1 }` | Find accounts belonging to a customer |
| `accounts` | `{ branch_id: 1, account_type: 1 }` | Filter accounts by branch and type |
| `transactions` | `{ account_id: 1, timestamp: -1 }` | Account transaction history, newest first |
| `transactions` | `{ timestamp: 1 }` | Date-range transaction queries |
| `loans` | `{ customer_id: 1, status: 1 }` | Find a customer's loans by status |

---

### 2.6 Transactions & Cursors (Units 9 & 10)

#### Multi-Document Transaction (Replica Set Required)
1. Enable replica set in `mongod.cfg`:
   ```yaml
   replication:
     replSetName: "rs0"
   ```
2. Initiate in `mongosh`:
   ```js
   rs.status()
   rs.initiate()
   rs.status()
   ```
3. Transfer money atomically across `accounts` and `transactions`:
   ```js
   const session = db.getMongo().startSession();
   function transferMoney(fromAccountHolder, toAccountHolder, amount) {
     try {
       session.startTransaction();
       const accounts = session.getDatabase("bank").getCollection("accounts");
       const transactions = session.getDatabase("bank").getCollection("transactions");

       const fromAccount = accounts.findOne({ _id: fromAccountHolder });
       const toAccount = accounts.findOne({ _id: toAccountHolder });
       if (!fromAccount || !toAccount) throw new Error("One or both accounts do not exist.");
       if (fromAccount.balance < amount) throw new Error("Insufficient funds in sender's account.");

       let flag = accounts.updateOne({ _id: fromAccountHolder }, { $inc: { balance: -amount } });
       if (flag.modifiedCount < 1) throw new Error("Failed to update sender's account.");

       flag = accounts.updateOne({ _id: toAccountHolder }, { $inc: { balance: amount } });
       if (flag.modifiedCount < 1) throw new Error("Failed to update receiver's account.");

       flag = transactions.insertMany([
         { account_id: fromAccountHolder, transaction_type: "Debit", amount: amount, timestamp: new Date(), description: `Debited to ${toAccountHolder}` },
         { account_id: toAccountHolder, transaction_type: "Credit", amount: amount, timestamp: new Date(), description: `Credited from ${fromAccountHolder}` }
       ]);
       if (flag.insertedCount < 2) throw new Error("Failed to update transaction log.");

       session.commitTransaction();
       print(`Transaction committed! Transferred ${amount} from ${fromAccountHolder} to ${toAccountHolder}.`);
     } catch (error) {
       session.abortTransaction();
       print("Transaction aborted due to error:", error.message);
     } finally {
       session.endSession();
     }
   }
   transferMoney("account_id_1", "account_id_2", 200);
   ```
- **Explanation:** If either balance update or the transaction log insert fails, `abortTransaction()` rolls back every change so money is never lost or duplicated.

#### Cursors (Unit 10: Examples 1–8)
```js
// 1. Iterate all customers with hasNext() / next()
const c1 = db.customers.find();
while (c1.hasNext()) { printjson(c1.next()); }

// 2. Accounts in a specific branch
const c2 = db.accounts.find({ branch_id: "branch_id_1" });
while (c2.hasNext()) { printjson(c2.next()); }

// 3. Transactions > 500 with forEach()
db.transactions.find({ amount: { $gt: 500 } }).forEach(tx => printjson(tx));

// 4. Pagination with skip() and limit()
db.customers.find().skip(0).limit(5).forEach(c => printjson(c));

// 5. Projection with cursor iteration
db.accounts.find({ balance: { $gt: 1000 } }, { customer_id: 1, balance: 1 })
  .forEach(a => print(`Customer: ${a.customer_id}, Balance: ${a.balance}`));

// 6. Aggregation cursor: max balance per branch
db.accounts.aggregate([{ $group: { _id: "$branch_id", maxBalance: { $max: "$balance" } } }])
  .forEach(r => print(`Branch: ${r._id}, Highest Balance: ${r.maxBalance}`));

// 7. Aggregation cursor: join customers with accounts
db.customers.aggregate([
  { $lookup: { from: "accounts", localField: "_id", foreignField: "customer_id", as: "accountDetails" } }
]).forEach(c => { print(`Customer: ${c.name}`); printjson(c.accountDetails); });

// 8. Latest 5 transactions for an account sorted descending
db.transactions.find({ account_id: "account_id_1" }).sort({ timestamp: -1 }).limit(5)
  .forEach(tx => printjson(tx));
```

---

## Part 3 · Approval Workflow Practice Exercises (`approval_workflow`) — E1 to E15

Switch to the database first:
```js
use approval_workflow
```

### Part A · CRUD (Day 3: E1–E7)

#### E1: List all of Karthik's requests (`karthik@approvalflow.test`), newest first. Show only `requestNo` and `status`, without `_id`.
```js
const karthik = db.users.findOne({ email: "karthik@approvalflow.test" });
db.requests.find(
  { "createdBy.userId": karthik._id },
  { _id: 0, requestNo: 1, status: 1 }
).sort({ createdAt: -1 })
```
- **Explanation:** First look up Karthik's user document to get his `_id` (`ObjectId("6744b0a1f1a2b3c4d5e6f005")`), then query `requests` by `"createdBy.userId"`, project only `requestNo` and `status` (`_id: 0`), and sort by `createdAt: -1`.
- **Expected Output (on `requests.json`):**
```json
[
  { "requestNo": "REQ-2026-000005", "status": "ESCALATED" },
  { "requestNo": "REQ-2026-000007", "status": "DRAFT" },
  { "requestNo": "REQ-2026-000006", "status": "APPROVED" },
  { "requestNo": "REQ-2026-000013", "status": "REJECTED" }
]
```

#### E2: How many `PENDING` requests are assigned to Meena? Use `countDocuments`, not aggregation.
```js
const meena = db.users.findOne({ email: "meena.reviewer@approvalflow.test" });
db.requests.countDocuments({
  "assignedReviewer.userId": meena._id,
  status: "PENDING"
})
```
- **Explanation:** Queries by Meena's `_id` (`ObjectId("6744b0a1f1a2b3c4d5e6f003")`) and `status: "PENDING"`.
- **Expected Output:** `1` (`REQ-2026-000009`). *(Note: `REQ-2026-000005` is also assigned to Meena, but its status is `ESCALATED`, not `PENDING`.)*

#### E3: Find the requests whose decision was made by an `ADMIN`. Show `requestNo` and `decision.reason`.
```js
db.requests.find(
  { "decision.by.role": "ADMIN" },
  { _id: 0, requestNo: 1, "decision.reason": 1 }
)
```
- **Explanation:** Uses nested dot notation `"decision.by.role"` to reach two levels inside the `decision` subdocument.
- **Expected Output:**
```json
[
  {
    "requestNo": "REQ-2026-000008",
    "decision": { "reason": "Escalation override: payment is time critical" }
  }
]
```

#### E4: Find the requests that were escalated at some point and are now `CLOSED`.
```js
db.requests.find(
  { "history.action": "ESCALATED", status: "CLOSED" },
  { _id: 0, requestNo: 1, status: 1 }
)
```
- **Explanation:** `"history.action": "ESCALATED"` matches any document where at least one element in the `history` array has `action: "ESCALATED"`. Combined with `status: "CLOSED"`, it finds escalated requests that finished.
- **Expected Output:**
```json
[
  { "requestNo": "REQ-2026-000008", "status": "CLOSED" }
]
```

#### E5: Return page 2 (size 4) of all non-deleted requests, sorted by `createdAt` descending, and print `totalPages`.
```js
const page = 2;
const size = 4;
const filter = { deleted: false };

const totalElements = db.requests.countDocuments(filter);
const totalPages = Math.ceil(totalElements / size);
print("totalPages:", totalPages);

db.requests.find(filter, { _id: 0, requestNo: 1, status: 1, createdAt: 1 })
  .sort({ createdAt: -1, _id: -1 })
  .skip((page - 1) * size)
  .limit(size)
```
- **Explanation:** `skip = (page - 1) * size = 4` skips page 1 (top 4 newest requests: `000010, 000009, 000004, 000003`). `REQ-2026-000007` has `deleted: true`, so `totalElements` is `12` and `totalPages = Math.ceil(12 / 4) = 3`.
- **Expected Output:**
  - `totalPages: 3`
  - Page 2 requests: `REQ-2026-000005`, `REQ-2026-000006`, `REQ-2026-000012`, `REQ-2026-000008`.

#### E6: Guarded update on Divya's DRAFT (`REQ-2026-000010`) vs her PENDING request (`REQ-2026-000009`).
```js
const divya = db.users.findOne({ email: "divya@approvalflow.test" });

// 1. Update on Divya's DRAFT (REQ-2026-000010)
const res1 = db.requests.updateOne(
  {
    requestNo: "REQ-2026-000010",
    "createdBy.userId": divya._id,
    status: "DRAFT",
    deleted: false
  },
  {
    $set: { title: "Cloud certification for engineering team" },
    $inc: { version: 1 },
    $currentDate: { updatedAt: true }
  }
);
print("Draft matchedCount:", res1.matchedCount);

// 2. Same guarded update on Divya's PENDING request (REQ-2026-000009)
const res2 = db.requests.updateOne(
  {
    requestNo: "REQ-2026-000009",
    "createdBy.userId": divya._id,
    status: "DRAFT",
    deleted: false
  },
  {
    $set: { title: "Updated title should be rejected" },
    $inc: { version: 1 },
    $currentDate: { updatedAt: true }
  }
);
print("Pending matchedCount:", res2.matchedCount);
```
- **Expected Output:**
  - First update (`REQ-2026-000010`): `matchedCount: 1` (modified successfully, `version` bumped from `1` to `2`).
  - Second update (`REQ-2026-000009`): `matchedCount: 0` (no change because `status` is `PENDING`, not `DRAFT`).
  - **HTTP error returned by the API for the second one:** `409 Conflict` (business error `NOT_EDITABLE` — only `DRAFT` requests can be edited).
- **Explanation:** Putting every business rule inside the `updateOne` filter makes the check and modification atomic in one operation, preventing race conditions.

#### E7: ADMIN deactivates Karthik using `findOneAndUpdate` to get the old value, then inserts a `USER_STATUS_CHANGED` audit entry.
```js
const admin = db.users.findOne({ email: "admin@approvalflow.test" });

const oldKarthik = db.users.findOneAndUpdate(
  { email: "karthik@approvalflow.test", active: true },
  {
    $set: { active: false },
    $inc: { version: 1 },
    $currentDate: { updatedAt: true }
  },
  { returnDocument: "before" }
);

if (oldKarthik) {
  db.audit_logs.insertOne({
    action: "USER_STATUS_CHANGED",
    actor: {
      userId: admin._id,
      email: admin.email,
      role: admin.role
    },
    entityType: "USER",
    entityId: oldKarthik._id.toString(),
    details: {
      before: { active: oldKarthik.active },
      after: { active: false }
    },
    at: new Date()
  });
}
```
- **Expected Output:** `oldKarthik.active` is `true`, Karthik's user document now has `active: false`, and a new `USER_STATUS_CHANGED` audit document is inserted with `details: { before: { active: true }, after: { active: false } }`.

---

### Part B · Aggregation (Day 4: E8–E12)

#### E8: For each category: total requests, approved and rejected (based on `decision.outcome`). Sort by total, highest first.
```js
db.requests.aggregate([
  {
    $group: {
      _id: "$category",
      total: { $sum: 1 },
      approved: {
        $sum: { $cond: [{ $eq: ["$decision.outcome", "APPROVED"] }, 1, 0] }
      },
      rejected: {
        $sum: { $cond: [{ $eq: ["$decision.outcome", "REJECTED"] }, 1, 0] }
      }
    }
  },
  {
    $project: {
      _id: 0,
      category: "$_id",
      total: 1,
      approved: 1,
      rejected: 1
    }
  },
  { $sort: { total: -1, category: 1 } }
])
```
- **Explanation:** `$cond` checks each document's `decision.outcome` inside `$sum`, adding `1` if it matches `"APPROVED"` or `"REJECTED"`, else `0`.
- **Expected Output (on `requests.json`):**
```json
[
  { "category": "IT", "total": 4, "approved": 1, "rejected": 1 },
  { "category": "FINANCE", "total": 3, "approved": 1, "rejected": 1 },
  { "category": "GENERAL", "total": 2, "approved": 2, "rejected": 0 },
  { "category": "HR", "total": 2, "approved": 0, "rejected": 1 },
  { "category": "PROCUREMENT", "total": 2, "approved": 0, "rejected": 0 }
]
```

#### E9: For each `USER`: total requests, real active (`PENDING` + `ESCALATED`) requests, and stored `activeRequestCount`. Should these two ever differ?
```js
db.users.aggregate([
  { $match: { role: "USER" } },
  {
    $lookup: {
      from: "requests",
      localField: "_id",
      foreignField: "createdBy.userId",
      as: "userRequests"
    }
  },
  {
    $project: {
      _id: 0,
      name: 1,
      email: 1,
      totalRequests: { $size: "$userRequests" },
      realActiveCount: {
        $size: {
          $filter: {
            input: "$userRequests",
            as: "r",
            cond: { $in: ["$$r.status", ["PENDING", "ESCALATED"]] }
          }
        }
      },
      storedActiveRequestCount: "$activeRequestCount"
    }
  },
  { $sort: { name: 1 } }
])
```
- **Expected Output (on `users.json` + `requests.json`):**
```json
[
  { "name": "Asha Nair", "email": "asha@approvalflow.test", "totalRequests": 5, "realActiveCount": 1, "storedActiveRequestCount": 1 },
  { "name": "Divya Menon", "email": "divya@approvalflow.test", "totalRequests": 3, "realActiveCount": 1, "storedActiveRequestCount": 1 },
  { "name": "Karthik Raj", "email": "karthik@approvalflow.test", "totalRequests": 4, "realActiveCount": 1, "storedActiveRequestCount": 1 },
  { "name": "Suresh Babu", "email": "suresh@approvalflow.test", "totalRequests": 1, "realActiveCount": 0, "storedActiveRequestCount": 0 }
]
```
- **Should these two ever differ?** **No.** In a properly implemented system they must always match, because `activeRequestCount` is a cached counter maintained atomically on `SUBMIT` (`$inc: 1` with compensation if transition fails) and on terminal decisions (`APPROVED` / `REJECTED` → `$inc: -1`). If they ever differ, it indicates a bug or missed compensating update.

#### E10: Average number of hours between `createdAt` and `submittedAt`, per priority. Round to one decimal place.
```js
db.requests.aggregate([
  { $match: { submittedAt: { $ne: null } } },
  {
    $project: {
      priority: 1,
      hoursToSubmit: {
        $divide: [{ $subtract: ["$submittedAt", "$createdAt"] }, 3600000]
      }
    }
  },
  {
    $group: {
      _id: "$priority",
      avgHours: { $avg: "$hoursToSubmit" }
    }
  },
  {
    $project: {
      _id: 0,
      priority: "$_id",
      avgHours: { $round: ["$avgHours", 1] }
    }
  },
  { $sort: { priority: 1 } }
])
```
- **Explanation:** Subtracting two BSON `Date` fields gives milliseconds. Dividing by `3600000` (`1000 * 60 * 60`) converts milliseconds to hours.
- **Expected Output (on `requests.json`):**
```json
[
  { "priority": "CRITICAL", "avgHours": 0.2 },
  { "priority": "HIGH", "avgHours": 5.9 },
  { "priority": "LOW", "avgHours": 0.1 },
  { "priority": "MEDIUM", "avgHours": 8.4 }
]
```

#### E11: From `audit_logs`: the top 3 users by number of actions in November 2026, with the list of distinct actions each one did.
```js
db.audit_logs.aggregate([
  {
    $match: {
      at: {
        $gte: ISODate("2026-11-01T00:00:00Z"),
        $lt: ISODate("2026-12-01T00:00:00Z")
      },
      "actor.userId": { $ne: null }
    }
  },
  {
    $group: {
      _id: "$actor.userId",
      email: { $first: "$actor.email" },
      actionCount: { $sum: 1 },
      distinctActions: { $addToSet: "$action" }
    }
  },
  { $sort: { actionCount: -1, email: 1 } },
  { $limit: 3 },
  {
    $project: {
      _id: 0,
      userId: "$_id",
      email: 1,
      actionCount: 1,
      distinctActions: 1
    }
  }
])
```
- **Explanation:** `$addToSet` collects unique `action` strings per user, automatically removing duplicates.
- **Expected Output (on `audit_logs.json`):**
```json
[
  {
    "email": "asha@approvalflow.test",
    "actionCount": 8,
    "distinctActions": ["LOGIN_SUCCESS", "REQUEST_CREATED", "REQUEST_SUBMITTED", "REQUEST_UPDATED"]
  },
  {
    "email": "divya@approvalflow.test",
    "actionCount": 7,
    "distinctActions": ["LOGIN_SUCCESS", "REQUEST_CREATED", "REQUEST_SUBMITTED", "REQUEST_UPDATED"]
  },
  {
    "email": "karthik@approvalflow.test",
    "actionCount": 7,
    "distinctActions": ["LOGIN_SUCCESS", "REQUEST_CREATED", "REQUEST_DELETED", "REQUEST_SUBMITTED"]
  }
]
```

#### E12: Percentage of submitted requests that breached the SLA, per priority, in the order `CRITICAL`, `HIGH`, `MEDIUM`, `LOW`.
```js
db.requests.aggregate([
  { $match: { submittedAt: { $ne: null } } },
  {
    $group: {
      _id: "$priority",
      submitted: { $sum: 1 },
      breached: { $sum: { $cond: ["$sla.breached", 1, 0] } }
    }
  },
  {
    $project: {
      _id: 0,
      priority: "$_id",
      submitted: 1,
      breached: 1,
      breachPercentage: {
        $round: [{ $multiply: [{ $divide: ["$breached", "$submitted"] }, 100] }, 1]
      },
      rank: { $indexOfArray: [["CRITICAL", "HIGH", "MEDIUM", "LOW"], "$_id"] }
    }
  },
  { $sort: { rank: 1 } },
  { $project: { rank: 0 } }
])
```
- **Explanation:** `$indexOfArray` converts the priority string into a numeric rank (`0..3`) so `$sort` orders by business severity rather than alphabetically.
- **Expected Output (on `requests.json`):**
```json
[
  { "priority": "CRITICAL", "submitted": 1, "breached": 1, "breachPercentage": 100 },
  { "priority": "HIGH", "submitted": 3, "breached": 1, "breachPercentage": 33.3 },
  { "priority": "MEDIUM", "submitted": 3, "breached": 0, "breachPercentage": 0 },
  { "priority": "LOW", "submitted": 3, "breached": 0, "breachPercentage": 0 }
]
```

---

### Part C · Indexing (Day 4: E13–E14)

*(Run `scripts/08-explain-performance.js` first to populate the 50,000-document `requests_perf` collection.)*

#### E13: Optimize the ADMIN list query on `requests_perf`
Query:
```js
db.requests_perf.find({ status: "PENDING", priority: { $in: ["HIGH", "CRITICAL"] } })
  .sort({ createdAt: -1 })
  .limit(20)
```
Commands:
```js
// 1. Drop all non-_id indexes
db.requests_perf.dropIndexes()

// 2. Create the optimal ESR index: Equality (status) -> Sort (createdAt) -> Range/$in (priority)
db.requests_perf.createIndex(
  { status: 1, createdAt: -1, priority: 1 },
  { name: "ix_admin_pending_created_priority" }
)

// 3. Verify with explain("executionStats")
db.requests_perf.find({ status: "PENDING", priority: { $in: ["HIGH", "CRITICAL"] } })
  .sort({ createdAt: -1 })
  .limit(20)
  .explain("executionStats")
```
- **Explanation (ESR Rule):**
  - `status: "PENDING"` is a single-value **E**quality filter, so it comes first.
  - `createdAt: -1` is the **S**ort field; placing it before `priority` (`$in` behaves like a range/multi-branch filter) lets MongoDB walk the index already sorted by `createdAt` descending with **no blocking `SORT` stage** and stop after reading ~20 matching documents (`totalDocsExamined` ≈ `20`, `nReturned: 20`, winning plan `LIMIT <- FETCH <- IXSCAN`).
  - *(Note: An alternative index `{ status: 1, priority: 1, createdAt: -1 }` uses `SORT_MERGE` across the two `$in` branches, which also avoids a blocking in-memory `SORT`, whereas `{ status: 1, createdAt: -1, priority: 1 }` avoids even the merge.)*

#### E14: Make the reviewer query a covered query (`totalDocsExamined: 0`)
Original query:
```js
find({ "assignedReviewer.userId": <some reviewer id>, status: "PENDING" }, { requestNo: 1, "sla.dueAt": 1 })
```
Solution:
```js
// 1. Create a compound index containing all filter fields + all projected fields
db.requests_perf.createIndex(
  { "assignedReviewer.userId": 1, status: 1, requestNo: 1, "sla.dueAt": 1 },
  { name: "ix_reviewer_pending_covered" }
)

// 2. Exclude _id in the projection so MongoDB does not have to fetch the document
const reviewerId = db.requests_perf.findOne({ "assignedReviewer.userId": { $ne: null } }).assignedReviewer.userId;
db.requests_perf.find(
  { "assignedReviewer.userId": reviewerId, status: "PENDING" },
  { _id: 0, requestNo: 1, "sla.dueAt": 1 }
).explain("executionStats")
```
- **Explanation:** A query is **covered** (`PROJECTION_COVERED <- IXSCAN`, `totalDocsExamined: 0`) only when **every field in the filter AND every field in the projection** lives in the index. MongoDB includes `_id` by default unless `_id: 0` is explicitly specified, so adding `_id: 0` to the projection and including `requestNo` and `"sla.dueAt"` in the index allows MongoDB to answer the query purely from index keys without touching any collection documents.

---

### Part D · Your Own Assignment (E15)

For your own Stage 1 project design (or the `user_registration_db` / `approval_workflow` module):

1. **Sample Documents & 3 Most Important Queries (`mongosh`):**
   ```js
   use user_registration_db
   db.users.insertMany([
     { firstName: "Arun", lastName: "Kumar", email: "arun@example.com", mobileNumber: "9876543210", status: "ACTIVE" },
     { firstName: "Meena", lastName: "Iyer", email: "meena@example.com", mobileNumber: "9123456780", status: "INACTIVE" }
   ])

   // Query 1: Find active users sorted by firstName
   db.users.find({ status: "ACTIVE" }, { _id: 0, firstName: 1, lastName: 1, email: 1 }).sort({ firstName: 1 })

   // Query 2: Lookup user by email (login / duplicate check)
   db.users.findOne({ email: "arun@example.com" })

   // Query 3: Guarded status update (only deactivate if currently ACTIVE)
   db.users.updateOne(
     { email: "arun@example.com", status: "ACTIVE" },
     { $set: { status: "INACTIVE" } }
   )
   ```

2. **Database Mechanism for Critical Business Rule (Unique Email Index):**
   ```js
   db.users.createIndex({ email: 1 }, { unique: true, name: "uk_users_email" })

   // Attempt duplicate insert -> rejected by MongoDB with E11000 duplicate key error
   db.users.insertOne({
     firstName: "Arun Duplicate",
     lastName: "Kumar",
     email: "arun@example.com",
     mobileNumber: "9999999999",
     status: "ACTIVE"
   })
   ```
   - **Expected Output:** `MongoServerError: E11000 duplicate key error collection: user_registration_db.users index: uk_users_email dup key: { email: "arun@example.com" }`.

3. **Create Indexes & Verify with `explain("executionStats")`:**
   ```js
   db.users.createIndex({ status: 1, firstName: 1 }, { name: "ix_users_status_firstName" })
   db.users.find({ status: "ACTIVE" }).sort({ firstName: 1 }).explain("executionStats")
   ```
   - **Expected Plan:** `FETCH <- IXSCAN(ix_users_status_firstName)` (no `COLLSCAN`, no in-memory `SORT`).
