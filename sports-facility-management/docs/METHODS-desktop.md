<!-- markdownlint-disable MD013 -->

# توثيق دوال برنامج سطح المكتب

برنامج مكتوب بلغة Java وواجهة Swing لإدارة العملاء وحجوزات ملاعب كرة القدم والبادل. ملفاته في المجلد `src`، ونقطة البدء هي `MainFrame`.

## بنية البرنامج

- الواجهة: `MainFrame` ونافذة النتائج المتداخلة `ResultFrame`.
- المنطق: `ReservationSystem` يدير العملاء والحجوزات والتحقق والحفظ والتحميل.
- النماذج: `Customer` و`Reservation` و`Equipment`.
- المنشآت: `SportsFacility` ثم `Pitch`، ويرث منها `FootballPitch` و`PadelCourt`.
- الواجهة البرمجية: `Payable`، وتطبقها `Reservation` و`Equipment`.
- هيكل البيانات: `LinkedList` المبنية من عقد `Node`.
- الاستثناءات: `DuplicateCustomerException`.

تشمل الجداول كل دالة وكل مُنشئ مكتوب صراحة في الشيفرة. تعبيرات lambda ليست مدرجة كدوال مستقلة. كلمة "لا شيء" تعني أنه لا توجد معاملات ولا قيمة مرجعة ولا استثناءات موثقة.

## `MainFrame`

النافذة الرئيسية ونقطة بدء البرنامج؛ قائمة جانبية تتنقل بين الصفحات.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public MainFrame()` | مُنشئ يستخدم الملفين `customers.dat` و`reservations.dat` في مجلد التشغيل. | لا شيء. |
| `public MainFrame(String customersFile, String reservationsFile)` | يبني النافذة وكل صفحاتها ويفتح الصفحة الرئيسية، دون تحميل بيانات ودون إظهار النافذة. | `customersFile` و`reservationsFile`: مسارا ملفي العملاء والحجوزات. |
| `public static void main(String[] args)` | تشغّل البرنامج على خيط أحداث Swing: تُظهر النافذة ثم تحمّل البيانات المحفوظة. | `args`: غير مستخدمة. |
| `private static JPanel createHeader(String text)` | تنشئ الشريط الأخضر العلوي للنافذة. | `text`: العنوان. ترجع لوحة الشريط. |
| `private JPanel createSidebar()` | تنشئ القائمة الجانبية وأزرارها وتربط أحداثها. | ترجع لوحة القائمة. |
| `private JButton addNavButton(JPanel sidebar, String text)` | تنشئ زر تنقل وتضيفه للقائمة مع مسافة صغيرة بعده. | `sidebar`: القائمة، `text`: نص الزر. ترجع الزر. |
| `private static JButton createButton(String text, Color color)` | تنشئ زرًا مسطحًا بنص أبيض عريض. | `text`: النص، `color`: لون الخلفية. ترجع الزر. |
| `private void showCard(String name, JButton nav)` | تفتح صفحة وتميّز زرها في القائمة. | `name`: اسم البطاقة، `nav`: زر الصفحة. |
| `private void selectNav(JButton nav)` | تميّز زر الصفحة المفتوحة وتعيد لون الزر السابق. | `nav`: الزر المطلوب تمييزه. |
| `private JPanel createHomePanel()` | تنشئ صفحة الترحيب. | ترجع لوحة الصفحة. |
| `private JPanel createForm(String title)` | تنشئ صفحة فارغة بعنوان أخضر مسطّر تضاف صفوفها من الأعلى للأسفل. | `title`: عنوان الصفحة. ترجع لوحة النموذج. |
| `private void addRow(JPanel form, String text, JComponent input)` | تضيف صفًا من تسمية وعنصر إدخال. | `form`: النموذج، `text`: التسمية، `input`: عنصر الإدخال. |
| `private JPanel createRow()` | تنشئ صفًا فارغًا محاذى لليسار. | ترجع لوحة الصف. |
| `private JTextField addField(JPanel form, String text)` | تضيف حقلًا نصيًا مع تسمية. | `form`: النموذج، `text`: التسمية. ترجع الحقل. |
| `private JButton addActionButton(JPanel form, String text)` | تضيف صف زر الإجراء دون ربط حدث. | `form`: النموذج، `text`: نص الزر. ترجع الزر. |
| `private JLabel addStatus(JPanel form)` | تضيف سطر الحالة، فارغًا في البداية، وبعده مساحة مرنة. | `form`: النموذج. ترجع تسمية الحالة. |
| `private JPanel createAddCustomerPanel()` | تنشئ صفحة إضافة عميل. | ترجع لوحة الصفحة. |
| `private JPanel createAddReservationPanel()` | تنشئ صفحة إضافة حجز مع اختيار نوع الملعب. | ترجع لوحة الصفحة. |
| `private void updatePitchInputs()` | تفعّل حقل السعة لكرة القدم، وخانة الملعب الداخلي للبادل. | لا شيء. |
| `private JPanel createRemoveCustomerPanel()` | تنشئ صفحة حذف عميل. | ترجع لوحة الصفحة. |
| `private JPanel createRemoveReservationPanel()` | تنشئ صفحة حذف حجز. | ترجع لوحة الصفحة. |
| `private JPanel createViewPanel()` | تنشئ صفحة عرض حجوزات عميل. | ترجع لوحة الصفحة. |
| `private JPanel createEquipmentPanel()` | تنشئ صفحة حساب رسوم المعدات. | ترجع لوحة الصفحة. |
| `private void addCustomer()` | تقرأ المدخلات وتتحقق منها (ومنها وجود `@` في البريد) وتضيف العميل. | تعرض الأخطاء، ومنها تكرار الرقم، في سطر الحالة. |
| `private void addReservation()` | تقرأ المدخلات وتنشئ الملعب بحسب نوعه وتضيف الحجز، وعند النجاح تفتح نافذة تأكيد. | تعرض الأخطاء في سطر الحالة. |
| `private void removeCustomer()` | تحذف العميل وحجوزاته دون طلب تأكيد. | تعرض الأخطاء في سطر الحالة. |
| `private void removeReservation()` | تحذف الحجز بالرقم المكتوب. | تعرض النتيجة أو الخطأ في سطر الحالة. |
| `private void viewReservations()` | تعرض حجوزات العميل في نافذة النتائج. | تعرض الأخطاء في سطر الحالة. |
| `private void calculateEquipmentFee()` | تحسب رسوم المعدات وتعرضها دون تخزينها، وترفض الناتج غير المنتهي. | تعرض الأخطاء في سطر الحالة. |
| `void saveData()` | تحفظ البيانات في الملفين وتعرض رسالة نجاح أو فشل. بعد فشل التحميل لا تستبدل الملفات الموجودة إلا بعد التأكيد، وتنسخها احتياطيًا أولًا. | تعالج `IOException` داخليًا. لا تحفظ شيئًا إذا رُفض التأكيد أو تعذر النسخ الاحتياطي. |
| `void loadData()` | تستبدل البيانات الحالية بمحتوى الملفين، وتبقيها كما هي عند الفشل. وعند الفشل مع وجود أحد الملفين تحذّر، ويصبح الحفظ فوقهما محتاجًا إلى تأكيد حتى ينجح تحميل أو حفظ مؤكَّد. | تعالج `IOException` و`ClassNotFoundException` و`RuntimeException` داخليًا. |
| `private boolean savedFileExists()` | تفحص وجود بيانات محفوظة قد يتلفها الحفظ. | ترجع `true` إذا وُجد أحد الملفين على الأقل. |
| `void loadOnStartup()` | تحمّل البيانات عند التشغيل إذا وُجد أحد الملفين على الأقل. | لا شيء. |
| `private static String readText(JTextField field, String what)` | تقرأ نصًا مطلوبًا. | `field`: الحقل، `what`: اسم المدخل في رسالة الخطأ. ترجع النص دون الفراغات الطرفية. ترمي `IllegalArgumentException` إذا كان فارغًا. |
| `private static int readPositiveInt(JTextField field, String what)` | تقرأ عددًا صحيحًا موجبًا. | `field` و`what` كما سبق. ترجع العدد. ترمي `IllegalArgumentException` إذا كان فارغًا أو غير صحيح أو خارج مدى `int` أو غير موجب. |
| `private static double readPositiveDouble(JTextField field, String what)` | تقرأ عددًا موجبًا منتهيًا. | `field` و`what` كما سبق. ترجع العدد. ترمي `IllegalArgumentException` إذا كان فارغًا أو غير رقمي أو غير منتهٍ أو غير موجب. |
| `private Customer findCustomer(int id)` | تبحث عن عميل يجب أن يكون موجودًا. | `id`: رقم العميل. ترجع العميل. ترمي `IllegalArgumentException` إذا لم يوجد. |
| `private void showSuccess(JLabel status, String message)` | تعرض رسالة نجاح باللون الأخضر. | `status`: سطر الحالة، `message`: الرسالة. |
| `private void showError(JLabel status, String message)` | تعرض رسالة خطأ باللون الأحمر. | `status`: سطر الحالة، `message`: الرسالة. |
| `protected void showMessage(String message, String title, int type)` | تعرض نافذة منبثقة؛ تعيد الاختبارات تعريفها. | `message`: الرسالة، `title`: العنوان، `type`: نوع الرسالة من `JOptionPane`. |
| `protected boolean confirmOverwrite(String message)` | تسأل هل تُستبدل الملفات المحفوظة، والإلغاء هو الخيار الافتراضي؛ تعيد الاختبارات تعريفها. | `message`: السؤال. ترجع `true` فقط إذا اختير الاستبدال. |
| `protected void showResult(String title, String text)` | تفتح نافذة ثانية للنتيجة؛ تعيد الاختبارات تعريفها. | `title`: العنوان، `text`: النص. |

## `ResultFrame`

صنف ساكن متداخل داخل `MainFrame`: نافذة تعرض النتائج والتأكيدات نصًا للقراءة فقط.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `ResultFrame(String title, String text)` | يبني النافذة: شريط عنوان ومنطقة نص قابلة للتمرير وزر إغلاق، دون إظهارها. | `title`: العنوان، `text`: النص. |

## `ReservationSystem`

منطق النظام: إضافة العملاء والحجوزات والتحقق والبحث والحذف والعرض والحفظ والتحميل.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public ReservationSystem()` | ينشئ نظامًا بقائمتين فارغتين. | لا شيء. |
| `public void addCustomer(Customer c) throws DuplicateCustomerException` | تضيف عميلًا إذا لم يكن رقمه مستخدمًا. | `c`: العميل. ترمي `DuplicateCustomerException` عند تكرار الرقم، و`NullPointerException` إذا كان `null`. |
| `public Reservation addReservation(String reservationIdText, Customer customer, Pitch pitch, int hours)` | تتحقق من المدخلات وتضيف حجزًا يشير إلى العميل المخزن بالرقم نفسه. لا تتحقق من توفر الملعب. | `reservationIdText`: رقم الحجز نصًا (صحيح موجب غير مكرر)، `customer`: عميل مسجل، `pitch`: ملعب بسعر موجب منتهٍ، `hours`: مدة موجبة. ترجع الحجز، أو `null` عند فشل التحقق. |
| `private Reservation fail(String message)` | تحفظ سبب رفض الحجز. | `message`: رسالة الخطأ. ترجع `null` دائمًا. |
| `public String getLastError()` | تعيد سبب فشل آخر استدعاء لـ `addReservation`. | ترجع الرسالة، أو `null` إذا نجح أو لم يحدث استدعاء. |
| `public Customer searchCustomer(int id)` | تبحث عن عميل بالمرور على القائمة. | `id`: رقم العميل. ترجع العميل أو `null`. |
| `public Reservation searchReservation(int reservationId)` | تبحث عن حجز برقمه. | `reservationId`: رقم الحجز. ترجع الحجز أو `null`. |
| `private Reservation searchReservation(int reservationId, int index)` | بحث تعاودي يبدأ من موضع في القائمة. | `reservationId`: رقم الحجز، `index`: موضع البداية (غير سالب). ترجع الحجز أو `null`. |
| `public boolean removeCustomer(int id)` | تحذف العميل وكل حجوزاته. | `id`: رقم العميل. ترجع `true` إذا وُجد وحُذف. |
| `public boolean removeReservation(int reservationId)` | تحذف حجزًا برقمه. | `reservationId`: رقم الحجز. ترجع `true` إذا حُذف. |
| `public String getCustomerReservationsText(Customer c)` | تبني نص حجوزات عميل. | `c`: العميل وقد يكون `null`. ترجع القائمة، أو ملاحظة بعدم وجود حجوزات، أو سطر "غير موجود". |
| `public String displayAllCustomers()` | تبني نص جميع العملاء دون طباعته. | ترجع النص. |
| `public String displayAllReservations()` | تبني نص جميع الحجوزات دون طباعته. | ترجع النص. |
| `public String displayAll()` | تجمع نص العملاء ثم نص الحجوزات. | ترجع النص المجمّع. |
| `public int getCustomerCount()` | تعيد عدد العملاء. | ترجع العدد. |
| `public int getReservationCount()` | تعيد عدد الحجوزات. | ترجع العدد. |
| `public void saveToFile(String customersFile, String reservationsFile) throws IOException` | تكتب الملفين أولًا في ملفين مؤقتين ثم تنقلهما إلى موضعهما، فلا يتغير شيء إذا فشلت الكتابة، ويُعاد ملف العملاء السابق إذا فشل النقل الثاني. النقلان ليسا خطوة واحدة، فتوقف الجهاز بينهما قد يترك ملفين غير متطابقين. | `customersFile` و`reservationsFile`: المساران. ترمي `IOException` عند فشل الكتابة أو الاستبدال. |
| `static Path backupFile(String filename) throws IOException` | تنسخ الملف إلى ملف جديد بجانبه يحمل التاريخ والوقت، دون الكتابة فوق ملف موجود. | `filename`: المسار. ترجع مسار النسخة. ترمي `IOException`. |
| `void moveFile(Path source, Path target) throws IOException` | تنقل ملفًا فوق آخر في خطوة واحدة إن دعم نظام الملفات ذلك؛ تعيد الاختبارات تعريفها لمحاكاة الفشل. | `source`: الملف المنقول، `target`: الملف المستبدَل. ترمي `IOException`. |
| `private static Path resolveTarget(String filename) throws IOException` | تحدد الملف الذي سيستبدله الحفظ، وتتبع الروابط الرمزية. | `filename`: المسار. ترجع المسار المطلق. ترمي `IOException` إذا كان مجلدًا أو ملفًا دون صلاحية كتابة. |
| `private static Path temporaryPath(Path target)` | تختار اسمًا غير مستخدم لملف مؤقت بجانب ملف البيانات دون إنشائه. | `target`: ملف البيانات. ترجع المسار المؤقت. |
| `private static void deleteIfPossible(Path file)` | تحذف ملفًا مؤقتًا إن وُجد وتتجاهل الفشل. | `file`: الملف. |
| `public void loadFromFile(String customersFile, String reservationsFile) throws IOException, ClassNotFoundException` | تحمّل الملفين، ولا تستبدل القائمتين إلا إذا نجح تحميلهما معًا. | `customersFile` و`reservationsFile`: المساران. ترمي `IOException` عند فشل القراءة أو فساد البيانات، و`ClassNotFoundException` إذا لم يوجد صنف. |
| `private static <T> void writeList(LinkedList<T> list, Path file, Path replaced) throws IOException` | تنشئ ملفًا جديدًا وتكتب فيه عدد العناصر ثم كل عنصر بالتسلسل (serialization)، وتثبّته على القرص، وتعطيه صلاحيات الملف الذي سيستبدله. | `list`: القائمة، `file`: الملف الجديد، `replaced`: ملف البيانات المستبدَل وقد لا يكون موجودًا. ترمي `IOException`. |
| `private static <T> LinkedList<T> readList(String filename, Class<T> type) throws IOException, ClassNotFoundException` | تقرأ قائمة كتبتها `writeList` وتتحقق من نوع كل عنصر. | `filename`: المسار، `type`: الصنف المتوقع. ترجع القائمة. ترمي `IOException` عند فشل القراءة أو عدد سالب أو نوع خاطئ، و`ClassNotFoundException`. |

## `LinkedList<T>`

قائمة مترابطة أحادية بسيطة تحتفظ بالرأس فقط.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public LinkedList()` | ينشئ قائمة فارغة. | لا شيء. |
| `public void add(T data)` | تضيف عنصرًا في آخر القائمة. | `data`: العنصر. |
| `public T get(int index)` | تعيد العنصر في موضع معين. | `index`: الموضع بدءًا من 0. ترجع العنصر. ترمي `IndexOutOfBoundsException` إذا كان الموضع سالبًا أو لا يقل عن حجم القائمة. |
| `public T remove(int index)` | تحذف العنصر في موضع معين. | `index`: الموضع بدءًا من 0. ترجع العنصر المحذوف. ترمي `IndexOutOfBoundsException` إذا كان الموضع سالبًا أو لا يقل عن حجم القائمة. |
| `public int size()` | تعدّ العناصر بالمرور من الرأس. | ترجع العدد. |
| `public Node<T> getHead()` | تعيد العقدة الأولى للمرور المباشر على القائمة. | ترجع الرأس أو `null`. |
| `public boolean isEmpty()` | تفحص خلو القائمة. | ترجع `true` إذا كانت فارغة. |
| `private Node<T> getNode(int index)` | تمشي من الرأس إلى العقدة المطلوبة. | `index`: الموضع بدءًا من 0. ترجع العقدة. ترمي `IndexOutOfBoundsException` إذا كان الموضع سالبًا أو لا يقل عن حجم القائمة. |

## `Node<T>`

حلقة في القائمة المترابطة: عنصر ومرجع للعقدة التالية.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public Node(T data)` | ينشئ عقدة بلا عقدة تالية. | `data`: العنصر. |

## `Customer`

عميل له اسم ورقم وبريد، وهويته رقمه.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public Customer(String name, int id, String email)` | ينشئ عميلًا دون تحقق من القيم. | `name`: الاسم، `id`: الرقم، `email`: البريد. |
| `public String getName()` | تعيد الاسم. | ترجع الاسم. |
| `public int getId()` | تعيد الرقم. | ترجع الرقم. |
| `public String getEmail()` | تعيد البريد. | ترجع البريد. |
| `public boolean equals(Object other)` | تعدّ العميلين متساويين إذا تطابق رقماهما. | `other`: كائن المقارنة. ترجع `true` عند التساوي. |
| `public int hashCode()` | رمز تجزئة مبني على الرقم. | ترجع الرمز. |
| `public String toString()` | وصف من سطر واحد: الاسم والرقم والبريد. | ترجع الوصف. |
| `public void display()` | تطبع نص `toString()` في المخرج القياسي. | لا شيء. |

## `Reservation`

حجز ملعب لعميل لعدد من الساعات، دون تاريخ أو وقت بدء.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public Reservation(int reservationId, Customer reservationCustomer, Pitch reservedPitch, int time)` | ينشئ حجزًا دون تحقق من القيم. | `reservationId`: رقم الحجز، `reservationCustomer`: العميل، `reservedPitch`: الملعب، `time`: المدة بالساعات. |
| `public Reservation(Reservation r)` | ينشئ نسخة سطحية تشارك العميل والملعب نفسيهما. | `r`: الحجز المنسوخ. يرمي `NullPointerException` إذا كان `null`. |
| `public double calculateFee()` | تحسب الرسوم: سعر الساعة مضروبًا في المدة. | ترجع الرسوم. |
| `public int getReservationId()` | تعيد رقم الحجز. | ترجع الرقم. |
| `public Customer getReservationCustomer()` | تعيد صاحب الحجز. | ترجع العميل. |
| `public Pitch getReservedPitch()` | تعيد الملعب المحجوز. | ترجع الملعب. |
| `public int getTime()` | تعيد المدة. | ترجع عدد الساعات. |
| `public String toString()` | ملخص من سطر واحد يستخدم في القوائم. | ترجع الملخص. |
| `public String getConfirmationText()` | تبني نص تأكيد الحجز متعدد الأسطر. | ترجع النص محاطًا بخطوط فاصلة. |
| `public void display()` | تطبع نص `toString()` في المخرج القياسي. | لا شيء. |

## `Equipment`

معدات مستأجرة: نوع وسعر ساعة وعدد ساعات.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public Equipment(String type, double hourlyRate, double rentHours)` | ينشئ استئجار معدات دون تحقق من القيم. | `type`: النوع، `hourlyRate`: سعر الساعة، `rentHours`: عدد الساعات وقد يكون كسريًا. |
| `public String getType()` | تعيد النوع. | ترجع النوع. |
| `public double getHourlyRate()` | تعيد سعر الساعة. | ترجع السعر. |
| `public double getRentHours()` | تعيد عدد ساعات الاستئجار. | ترجع العدد. |
| `public double calculateFee()` | تحسب الرسوم: السعر مضروبًا في الساعات. | ترجع الرسوم. |
| `public String toString()` | وصف من سطر واحد مع الرسوم الإجمالية بالريال. | ترجع الوصف. |
| `public void display()` | تطبع نص `toString()` في المخرج القياسي. | لا شيء. |

## `SportsFacility`

صنف مجرد أساس لكل منشأة، ويحمل رقم المنشأة.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public SportsFacility(int facilityID)` | يضبط رقم المنشأة. | `facilityID`: الرقم. |
| `public int getFacilityID()` | تعيد رقم المنشأة. | ترجع الرقم. |
| `public abstract void display()` | دالة مجردة لطباعة تفاصيل المنشأة. | لا شيء. |

## `Pitch`

ملعب يؤجَّر بالساعة، وهو أساس نوعي الملاعب.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public Pitch(int facilityID, double hourlyRate)` | ينشئ ملعبًا دون تحقق من القيم. | `facilityID`: رقم المنشأة، `hourlyRate`: سعر الساعة. |
| `public double getHourlyRate()` | تعيد سعر الساعة. | ترجع السعر. |
| `public String toString()` | وصف برقم المنشأة وسعر الساعة. | ترجع الوصف. |
| `public void display()` | تطبع نص `toString()` في المخرج القياسي. | لا شيء. |

## `FootballPitch`

ملعب كرة قدم له حد أقصى من اللاعبين.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public FootballPitch(int facilityId, double hourlyRate, int capacity)` | ينشئ ملعب كرة قدم دون تحقق من القيم. | `facilityId`: رقم المنشأة، `hourlyRate`: سعر الساعة، `capacity`: أقصى عدد لاعبين. |
| `public int getCapacity()` | تعيد السعة. | ترجع السعة. |
| `public String toString()` | تضيف النوع والسعة إلى وصف الملعب. | ترجع الوصف. |

## `PadelCourt`

ملعب بادل داخلي أو خارجي.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public PadelCourt(int facilityId, double hourlyRate, boolean isIndoor)` | ينشئ ملعب بادل دون تحقق من القيم. | `facilityId`: رقم المنشأة، `hourlyRate`: سعر الساعة، `isIndoor`: `true` للداخلي. |
| `public boolean isIndoor()` | تفحص إن كان الملعب داخليًا. | ترجع `true` للداخلي. |
| `public String toString()` | تضيف النوع وحالة الداخلي إلى وصف الملعب. | ترجع الوصف. |

## `Payable`

واجهة لكل ما له رسوم قابلة للحساب.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `double calculateFee()` | تحسب الرسوم. | ترجع الرسوم. |

## `DuplicateCustomerException`

استثناء مفحوص يُرمى عند إضافة عميل برقم مستخدم.

| التوقيع | ما تفعله | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `public DuplicateCustomerException(String message)` | ينشئ الاستثناء برسالة. | `message`: نص الرسالة. |
