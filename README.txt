# Campus Canteen Pre-Order and Queue Management
### GUI VERSION – Java Swing

## RUN

**Windows:** Double-click `run.bat` (or run `javac *.java` followed by `java CanteenGUI`).

**Mac/Linux:** Run `./run.sh` (or run `javac *.java` followed by `java CanteenGUI`).

**Requirements:**
- A normal JDK (Java 11 or newer).
- A computer with a screen.
- Run the application from inside this folder so that `menu.txt` and the `images` folder are found.

---

## WHO CAN SEE WHAT

### Student
- Select **Continue as Student** (no password).
- Can see only:
  - Photo menu
  - Cart
  - Order tracking
- Cannot see kitchen, admin, analytics, activity log, exact stock or time estimates anywhere.

### Kitchen
- Select **Staff sign in → Kitchen**.
- Password: `kitchen123`
- Can see only the **Live Queue**.

### Admin
- Select **Staff sign in → Admin**.
- Password: `admin123`
- Can see:
  - Live Queue
  - Menu & Stock
  - Analytics
  - Activity Log

**Note:** The demo passwords are shown on the sign-in box. Set `SHOW_DEMO_HINT = false` in `CanteenApp.java` to hide them.

---

## STUDENT RULES

- Stock is hidden until an item is almost gone:
  - **5 or fewer:** "Only N left"
  - **0:** "Sold out"
  - Change `MenuItem.LOW_STOCK_LIMIT` to adjust this number.
- **Add to Cart** and the delete (bin) button sit next to every dish.
- The bin button removes that dish from the cart.
- No prep time, queue position or estimated wait is shown to students.
- Students see only these order status steps:

  `Placed → Preparing → Ready → Collected`

---

## STAFF FEATURES

### 1. Live Queue
- Counters
- FIFO queue strip
- Order table
- FULL ESTIMATED TIME (total + per-order wait)
- Start preparing next
- Mark READY
- Mark COLLECTED

### 2. Menu & Stock
- Exact stock for every dish
- Stock updates
- Add new dish with:
  - Name
  - Category
  - Price
  - Prep time
  - Stock
  - Photo

### 3. Analytics
- Orders
- Revenue
- Average order
- Best seller
- Items-sold bar chart
- Category donut
- Text report

**Start new day:**
- Saves today's report to the `reports` folder.
- Resets all graphs to zero.
- Orders still in the kitchen stay in the queue.

### 4. Activity Log
- Records what the system did after every click.
- Admin only.

---

## PHOTOS

- `images/` holds one photo per dish.
- File name = dish name in lowercase with `_` for spaces.

**Example:**

`Veg Thali → images/veg_thali.jpg`

- To change a photo, replace the file.
- A dish with no photo gets a coloured placeholder.
- The supplied photos are generated illustrations. Replace them with real photos any time.

---

## DARK / LIGHT MODE

- The sun/moon switch is available on every screen.
- Top right on the student and login screens.
- Bottom of the staff sidebar.

---

## NO SAMPLE ORDERS

- The program starts with no orders.
- Only real orders placed while it runs appear.
- Orders are not saved between runs.
- `menu.txt` (16 sample dishes) is still loaded so there is something to order.
- `sales_report.txt` is written when you close the window.

---

## FILES

| File | Description |
|---|---|
| `CanteenGUI.java` | The window (starts the app) |
| `CanteenApp.java` | Owns the logic objects, switches between screens, activity log, toast messages |
| `LoginView.java` | Entry screen + staff sign-in box |
| `StudentView.java` | Menu cards, cart, order tracking |
| `StaffShell.java` | Staff sidebar + page switching (what each role may open) |
| `KitchenView.java` | Live queue |
| `AdminView.java` | Menu & stock |
| `AnalyticsView.java` | Analytics |
| `LogView.java` | Activity log |
| `Kpi.java` | Small stat card |
| `Theme.java` | Dark/light colours, fonts |
| `Icons.java` | Vector icons |
| `Ui.java` | Custom buttons, cards, fields, dialogs, tables |
| `ImageStore.java` | Photo loading |
| `MenuItem`, `MenuManager`, `Order`, `OrderLine`, `OrderStatus`, `OrderManager`, `KitchenManager`, `SalesAnalytics`, `InvalidOrderException` | The same core logic classes used by the terminal version |
