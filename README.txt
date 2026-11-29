Campus Canteen Pre-Order and Queue Management - GUI VERSION (Java Swing)

RUN
  Windows  : double-click run.bat   (or: javac *.java  then  java CanteenGUI)
  Mac/Linux: ./run.sh               (or: javac *.java  then  java CanteenGUI)
  Needs a normal JDK (Java 11 or newer) on a computer with a screen.
  Run it from inside this folder so menu.txt and the images folder are found.

WHO CAN SEE WHAT
  Student  : "Continue as Student" (no password). Sees only the photo menu, cart and order tracking.
             No kitchen, admin, analytics, activity log, exact stock or time estimates anywhere.
  Kitchen  : "Staff sign in" -> Kitchen -> password kitchen123. Sees only the Live Queue.
  Admin    : "Staff sign in" -> Admin   -> password admin123.  Sees Live Queue, Menu & Stock,
             Analytics and Activity Log.
  (The demo passwords are shown on the sign-in box. Set SHOW_DEMO_HINT = false in CanteenApp.java to hide them.)

STUDENT RULES
  - Stock is hidden until an item is almost gone: "Only N left" appears at 5 or fewer, "Sold out" at 0.
    (change MenuItem.LOW_STOCK_LIMIT to move that number)
  - Add to Cart and the delete (bin) button sit next to every dish. The bin removes that dish from the cart.
  - No prep time, queue position or estimated wait is shown to students, only the status steps
    Placed > Preparing > Ready > Collected.

STAFF FEATURES
  Live Queue    : counters, FIFO queue strip, order table, FULL ESTIMATED TIME (total + per order wait),
                  Start preparing next / Mark READY / Mark COLLECTED
  Menu & Stock  : exact stock for every dish, stock update, add new dish (name, category, price, prep, stock, photo)
  Analytics     : orders, revenue, average order, best seller, items-sold bar chart, category donut, text report.
                  "Start new day" saves today's report to the reports folder and resets all graphs to zero
                  (orders still in the kitchen stay in the queue).
  Activity Log  : what the system did after every click (admin only)

PHOTOS
  images/ holds one photo per dish. File name = dish name in lower case with _ for spaces
  (Veg Thali -> images/veg_thali.jpg). To change a photo, replace the file. A dish with no photo gets a
  coloured placeholder. The supplied photos are generated illustrations, replace them with real photos any time.

DARK / LIGHT MODE
  The sun/moon switch is on every screen (top right on the student and login screens, bottom of the staff sidebar).

NO SAMPLE ORDERS
  The program starts with no orders. Only real orders placed while it runs appear. Orders are not saved between runs.
  menu.txt (16 sample dishes) is still loaded so there is something to order.
  sales_report.txt is written when you close the window.

FILES
  CanteenGUI.java     the window (starts the app)
  CanteenApp.java     owns the logic objects, switches between screens, activity log, toast messages
  LoginView.java      entry screen + staff sign-in box
  StudentView.java    menu cards, cart, order tracking
  StaffShell.java     staff sidebar + page switching (what each role may open)
  KitchenView.java    live queue          AdminView.java  menu & stock      AnalyticsView.java  analytics
  LogView.java        activity log        Kpi.java        small stat card
  Theme.java          dark/light colours, fonts       Icons.java  vector icons
  Ui.java             custom buttons, cards, fields, dialogs, tables       ImageStore.java  photo loading
  MenuItem, MenuManager, Order, OrderLine, OrderStatus, OrderManager, KitchenManager, SalesAnalytics,
  InvalidOrderException  - the same core logic classes used by the terminal version
