<!-- markdownlint-disable MD013 -->

# توثيق دوال تطبيق الويب

يشرح هذا الملف كل دالة ومُنشئ في تطبيق Spring Boot الموجود في `web/src/main/java`، ثم دوال JavaScript في `app.js` و`sw.js`.

## الطبقات

| الحزمة | مسؤوليتها |
| --- | --- |
| `config` | إعدادات التطبيق، وإنشاء المكوّنات الأساسية، وتجهيز البيانات عند بدء التشغيل. |
| `domain` | كائنات المجال: العملاء والملاعب والمعدات والحجوزات والقائمة المترابطة. |
| `security` | تسجيل الدخول والصلاحيات وترويسات الأمان وتقييد محاولات الدخول الفاشلة. |
| `service` | قواعد العمل: الحسابات والحجز والتذاكر والفواتير والتقويم والتقارير والرسوم. |
| `store` | حفظ البيانات في الذاكرة وفي ملفات JSON بكتابة ذرّية. |
| `web` | المتحكّمات (Controllers) والنماذج وتنسيق الصفحات وتفضيلات اللغة والمظهر. |

## مسار طلب الحجز

1. يرسل المتصفح الطلب `POST /book/{pitchId}` فيمرّ بمرشّحات الأمان: يجب أن يكون المستخدم مسجّلًا ورمز CSRF صحيحًا.
2. تقرأ `BookController.book` حقول النموذج وتحوّلها إلى `BookingRequest`.
3. تفتح `BookingService.book` معاملة تغيير عبر `DataStore.write` بقفل حصري.
4. داخل القفل تتحقق من الطلب وتسعّره، ثم من حد الحجوزات القادمة، ثم من عدم تداخل الوقت.
5. تُضاف `Reservation` إلى نسخة من القائمة، وتُكتب إلى `reservations.json` عبر `AtomicFileWriter`، ثم تُنشر في الذاكرة.
6. عند النجاح يُوجَّه المستخدم إلى `/tickets/{id}`. وعند مخالفة قاعدة تُعرض صفحة الحجز برسالة الخطأ وبرمز الحالة المناسب (400 أو 404 أو 409).
7. تعرض صفحة التذكرة رمز QR يحوي رابط تحقق فيه رمز موقّع من `TicketSigner`.

أثناء اختيار الخيارات يطلب `app.js` السعر من `GET /book/{pitchId}/quote`، فالسعر يُحسب دائمًا في الخادم.

## الحزمة الجذرية `com.sportsfacility`

### `SportsFacilityApplication`

نقطة تشغيل التطبيق.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `main(String[] args)` | تشغّل تطبيق Spring. | `args`: وسائط سطر الأوامر. |

## الحزمة `config`

### `AppConfig`

تعرّف المكوّنات الأساسية للتطبيق.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Clock clock()` | توفّر ساعة بتوقيت `Asia/Riyadh`. | تُرجع الساعة. |
| `DataStore dataStore(AppProperties properties)` | تفتح مخزن البيانات في المجلد المضبوط. | تُرجع المخزن. |
| `TicketSigner ticketSigner(AppProperties properties, DataStore store)` | تنشئ موقّع التذاكر. | الإعدادات والمخزن. تُرجع الموقّع. |
| `static String ticketSecret(AppProperties properties)` | تحدد مفتاح التوقيع. في وضع العرض دون مفتاح مضبوط تولّد مفتاحًا عشوائيًا وتحفظه في `ticket.secret`. | تُرجع المفتاح. ترمي `IllegalStateException` إذا غاب المفتاح المطلوب أو قصر عن 32 حرفًا أو تلف ملفه أو تعذرت قراءته أو كتابته. |
| `MessageSource messageSource()` | تحمّل ملفات الترجمة `i18n/messages` بترميز UTF-8. | تُرجع مصدر الرسائل. |

### `AppProperties`

سجل (record) لإعدادات `app.*`: `dataDir` و`demoMode` و`ticketSecret` و`adminEmail` و`adminPassword` و`baseUrl`. لا يحوي دوال أو مُنشئات مكتوبة صراحةً.

### `StartupSeeder`

يعمل قبل استقبال الطلبات: يجهّز حساب المدير، وبيانات العرض في وضع العرض.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `StartupSeeder(AppProperties properties, AccountService accounts, DataStore store, Clock clock)` | مُنشئ المكوّن. | الإعدادات وخدمة الحسابات والمخزن والساعة. |
| `void afterSingletonsInstantiated()` | تنفّذ أعمال بدء التشغيل. | ترمي `IllegalStateException` إذا ضُبط بريد المدير أو كلمة مروره دون الآخر، أو تعذر تجهيزه. |
| `private void seedDemo()` | تنشئ حسابات العرض، ثم حجوزات تجريبية إذا كانت حسابات العملاء صالحة ولا توجد حجوزات. | لا معاملات ولا إرجاع. |
| `private Customer demoAccount(String name, String email, String password, Role role)` | تُرجع حساب العرض صاحب البريد أو تنشئه. | تُرجع `null` إذا كان البريد لحساب غير تجريبي. ترمي `IllegalStateException` إذا ظهر البريد مستخدمًا أثناء الإنشاء. |
| `private static String randomPassword()` | تولّد كلمة مرور عشوائية من 24 بايتًا. | تُرجعها بترميز Base64. |
| `private void seedReservations(Customer main, List<Customer> others)` | تنشئ حجوزات من قبل 29 يومًا إلى 5 أيام قادمة ببذرة ثابتة، في معاملة واحدة. | `main`: العميل التجريبي، `others`: العملاء الآخرون. |

## الحزمة `domain`

### `Customer`

حساب مسجّل، ويتساوى عميلان إذا تساوى رقمهما.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Customer(String name, int id, String email, String passwordHash, Role role, boolean demo, Instant createdAt)` | ينشئ عميلًا. | يرمي `NullPointerException` لقيمة ناقصة، و`IllegalArgumentException` لرقم غير موجب. |
| `String getName()` | اسم العرض. | تُرجع الاسم. |
| `int getId()` | رقم العميل. | تُرجع الرقم. |
| `String getEmail()` | البريد الإلكتروني. | تُرجع البريد. |
| `String getPasswordHash()` | بصمة كلمة المرور. | تُرجع البصمة. |
| `Role getRole()` | الدور. | تُرجع `Role`. |
| `boolean isDemo()` | هل الحساب تجريبي. | تُرجع قيمة منطقية. |
| `Instant getCreatedAt()` | وقت إنشاء الحساب. | تُرجع الوقت. |
| `boolean equals(Object other)` | تقارن بالرقم. | `other`: الكائن المقارن. تُرجع قيمة منطقية. |
| `int hashCode()` | رمز تجزئة من الرقم. | تُرجع عددًا. |
| `String toString()` | وصف قصير دون بيانات شخصية. | تُرجع `Customer <id>`. |
| `static String emailKey(String email)` | مفتاح مقارنة عناوين البريد: يقص الفراغات ويحوّل إلى أحرف صغيرة ثم يوحّد الأحرف التي تشترك في الحرف الكبير (مثل U+0131 و`i`، وU+017F و`s`). للمقارنة فقط لا للتخزين. | تُرجع المفتاح، ونصًا فارغًا لقيمة `null`. |

### `DuplicateCustomerException`

استثناء مفحوص: البريد مستخدم من قبل.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `DuplicateCustomerException(String message)` | ينشئ الاستثناء. | `message`: وصف المشكلة. |

### `Equipment`

معدات مستأجرة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Equipment(String type, BigDecimal hourlyRate, int rentHours, int quantity)` | ينشئ بند استئجار. | يرمي `NullPointerException` لنوع أو سعر ناقص، و`IllegalArgumentException` لقيمة غير موجبة. |
| `String getType()` | رمز المعدة. | تُرجع الرمز. |
| `BigDecimal getHourlyRate()` | سعر القطعة في الساعة. | تُرجع السعر. |
| `int getRentHours()` | ساعات الاستئجار. | تُرجع العدد. |
| `int getQuantity()` | عدد القطع. | تُرجع العدد. |
| `BigDecimal calculateFee()` | السعر × الساعات × الكمية. | تُرجع المبلغ بالريال. |

### `FootballPitch`

ملعب كرة قدم.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `FootballPitch(int facilityID, BigDecimal hourlyRate, int capacity)` | ينشئ الملعب. | يرمي `IllegalArgumentException` لرقم أو سعر أو سعة غير موجبة، و`NullPointerException` لسعر ناقص. |
| `int getCapacity()` | سعة اللاعبين. | تُرجع العدد. |
| `Sport getSport()` | الرياضة. | تُرجع `FOOTBALL`. |
| `String getKind()` | رمز النوع. | تُرجع `football`. |
| `Pitch withRate(BigDecimal rate)` | نسخة بسعر آخر. | `rate`: السعر. ترمي `IllegalArgumentException` لسعر غير موجب. |

### `LinkedList<T>`

قائمة مترابطة أحادية غير آمنة للخيوط، يحميها قفل المخزن.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `LinkedList()` | ينشئ قائمة فارغة. | لا معاملات. |
| `LinkedList(Iterable<? extends T> source)` | ينشئ نسخة سطحية. | `source`: العناصر المنسوخة. |
| `void add(T data)` | تضيف في آخر القائمة. | `data`: العنصر. |
| `T get(int index)` | العنصر عند الموضع (من 0). | ترمي `IndexOutOfBoundsException` لموضع خاطئ. |
| `void set(int index, T data)` | تستبدل العنصر. | ترمي `IndexOutOfBoundsException`. |
| `T remove(int index)` | تحذف العقدة عند الموضع. | تُرجع المحذوف. ترمي `IndexOutOfBoundsException`. |
| `int size()` | عدد العناصر. | تُرجع العدد. |
| `Node<T> getHead()` | العقدة الأولى. | تُرجع `null` للقائمة الفارغة. |
| `boolean isEmpty()` | هل القائمة فارغة. | تُرجع قيمة منطقية. |
| `Stream<T> stream()` | تيار مرتّب على العناصر. | تُرجع `Stream`. |
| `Iterator<T> iterator()` | مُكرِّر يبدأ من الرأس ولا يدعم الحذف. | تُرجع `Iterator`. |
| `boolean hasNext()` | في المُكرِّر الداخلي: هل بقي عنصر. | تُرجع قيمة منطقية. |
| `T next()` | في المُكرِّر الداخلي: العنصر الحالي ثم التقدّم. | ترمي `NoSuchElementException` عند النهاية. |
| `private Node<T> getNode(int index)` | تصل إلى العقدة عند الموضع. | ترمي `IndexOutOfBoundsException`. |

### `Node<T>`

عقدة في القائمة المترابطة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Node(T data)` | ينشئ عقدة بلا تالية. | `data`: البيانات. |

### `PadelCourt`

ملعب بادل داخلي أو خارجي.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `PadelCourt(int facilityID, BigDecimal hourlyRate, boolean indoor)` | ينشئ الملعب. | يرمي `IllegalArgumentException` أو `NullPointerException` لرقم أو سعر غير صالح. |
| `boolean isIndoor()` | هل الملعب داخلي. | تُرجع قيمة منطقية. |
| `Sport getSport()` | الرياضة. | تُرجع `PADEL`. |
| `String getKind()` | رمز النوع. | تُرجع `padel-indoor` أو `padel-outdoor`. |
| `Pitch withRate(BigDecimal rate)` | نسخة بسعر آخر. | ترمي `IllegalArgumentException` لسعر غير موجب. |

### `Payable`

واجهة لكل ما له رسوم.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `BigDecimal calculateFee()` | تحسب الرسوم. | تُرجع المبلغ بالريال. |

### `Pitch`

ملعب يُستأجر بالساعة (صنف مجرّد).

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `protected Pitch(int facilityID, BigDecimal hourlyRate)` | يهيّئ البيانات المشتركة. | يرمي `NullPointerException` أو `IllegalArgumentException`. |
| `BigDecimal getHourlyRate()` | سعر الساعة. | تُرجع السعر. |
| `abstract Sport getSport()` | رياضة الملعب. | تُرجع `Sport`. |
| `abstract String getKind()` | رمز ثابت لترجمة الاسم. | تُرجع الرمز. |
| `abstract Pitch withRate(BigDecimal rate)` | نسخة بسعر آخر لتثبيت سعر الحجز. | `rate`: السعر. |
| `String toString()` | وصف بالرقم والسعر والنوع. | تُرجع نصًا. |

### `Reservation`

حجز غير قابل للتعديل يحمل الأسعار المتفق عليها وقت الحجز.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Reservation(int reservationId, Customer reservationCustomer, Pitch reservedPitch, LocalDate date, int startHour, int time, List<Equipment> equipment, ReservationStatus status, Instant createdAt, Instant cancelledAt)` | ينشئ حجزًا، و`cancelledAt` يقبل `null`. | يرمي `IllegalArgumentException` لرقم أو وقت غير صالح، و`NullPointerException` لقيمة مطلوبة ناقصة. |
| `Reservation cancelled(Instant when)` | نسخة ملغاة دون تغيير الأصل. | `when`: وقت الإلغاء. |
| `BigDecimal calculateFee()` | رسوم الملعب مع المعدات. | تُرجع الإجمالي. |
| `BigDecimal getPitchFee()` | رسوم الملعب وحده. | تُرجع السعر × المدة. |
| `boolean overlaps(int pitchId, LocalDate otherDate, int otherStart, int otherHours)` | هل يتقاطع مع فترة على الملعب واليوم نفسيهما، بغض النظر عن الحالة. | تُرجع `true` عند التداخل. |
| `int getReservationId()` | رقم الحجز. | تُرجع الرقم. |
| `Customer getReservationCustomer()` | صاحب الحجز. | تُرجع العميل. |
| `Pitch getReservedPitch()` | الملعب بسعره المتفق عليه. | تُرجع الملعب. |
| `LocalDate getDate()` | يوم اللعب. | تُرجع التاريخ. |
| `int getStartHour()` | ساعة البداية. | تُرجع الساعة. |
| `int getEndHour()` | ساعة النهاية (حتى 24). | تُرجع البداية + المدة. |
| `int getTime()` | المدة بالساعات. | تُرجع العدد. |
| `List<Equipment> getEquipment()` | المعدات. | تُرجع قائمة غير قابلة للتعديل. |
| `ReservationStatus getStatus()` | الحالة. | تُرجع الحالة. |
| `boolean isConfirmed()` | هل الحجز مؤكد. | تُرجع قيمة منطقية. |
| `Instant getCreatedAt()` | وقت الحجز. | تُرجع الوقت. |
| `Instant getCancelledAt()` | وقت الإلغاء. | تُرجع `null` إن لم يُسجّل. |
| `LocalDateTime getStart()` | تاريخ ووقت البداية. | تُرجع `LocalDateTime`. |
| `LocalDateTime getEnd()` | تاريخ ووقت النهاية، والساعة 24 هي منتصف الليل التالي. | تُرجع `LocalDateTime`. |

### `ReservationStatus` و`Role` و`Sport`

تعدادات بلا دوال مكتوبة: حالة الحجز (`CONFIRMED`، `CANCELLED`)، والدور (`CUSTOMER`، `ADMIN`)، والرياضة (`FOOTBALL`، `PADEL`).

### `SportsFacility`

الأساس المشترك لكل مرفق يُحجز.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `protected SportsFacility(int facilityID)` | يضبط رقم المرفق. | يرمي `IllegalArgumentException` لرقم غير موجب. |
| `int getFacilityID()` | رقم المرفق. | تُرجع الرقم. |

## الحزمة `security`

### `AppUser`

المستخدم المسجّل كما يراه Spring Security.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `AppUser(Customer customer, boolean enabled)` | ينسخ بيانات الحساب. | `enabled`: هل يُسمح بالدخول. |
| `int getId()` | رقم العميل. | تُرجع الرقم. |
| `String getName()` | اسم العرض. | تُرجع الاسم. |
| `boolean isAdmin()` | هل هو مدير. | تُرجع قيمة منطقية. |
| `Collection<? extends GrantedAuthority> getAuthorities()` | صلاحية واحدة مشتقة من الدور. | تُرجع مثل `ROLE_ADMIN`. |
| `String getPassword()` | بصمة كلمة المرور. | تُرجع البصمة. |
| `String getUsername()` | اسم الدخول وهو البريد. | تُرجع البريد. |
| `boolean isEnabled()` | هل الحساب مفعّل. | تُرجع قيمة منطقية. |
| `boolean equals(Object other)` | تقارن بالرقم. | تُرجع قيمة منطقية. |
| `int hashCode()` | رمز تجزئة. | تُرجع الرقم. |

### `LimitedPasswordEncoder`

تشفير BCrypt بكلفة 12 لا يقبل ما يتجاوز 72 بايتًا.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `String encode(CharSequence raw)` | تحسب بصمة كلمة المرور. | ترمي `IllegalArgumentException` إذا تجاوزت 72 بايتًا. |
| `boolean matches(CharSequence raw, String encoded)` | تطابق كلمة المرور مع البصمة. | تُرجع `false` لقيمة `null` أو طويلة أو غير مطابقة. |

### `LoginThrottle` و`Bucket`

يقيّد المحاولات خلال 15 دقيقة: 5 لكل بريد وعميل، و30 لكل عميل، في الذاكرة فقط. السجل الداخلي `Bucket` يحمل `count` و`since` دون دوال مكتوبة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `LoginThrottle(Clock clock)` | ينشئ مقيّدًا فارغًا. | `clock`: ساعة قياس النافذة. |
| `synchronized boolean tryAcquire(String email, String client)` | تحسب المحاولة إذا سمح الحدّان، وكل كتابات البريد التي تشير إلى الحساب نفسه تشترك في عدّاد واحد. | `email`: البريد كما كُتب، `client`: عنوان العميل. تُرجع `false` عند المنع. |
| `synchronized void succeeded(String email, String client)` | بعد نجاح الدخول تحذف عدّاد البريد وتنقص عدّاد العميل واحدًا. | البريد كما كُتب والعميل. |
| `synchronized void reset()` | تمسح كل العدّادات. | لا معاملات. |
| `private static String accountKey(String email, String client)` | تبني مفتاح عدّاد البريد والعميل باستخدام `Customer.emailKey`. | تُرجع المفتاح. |
| `private static boolean expired(Bucket bucket, Instant now)` | هل انتهت نافذة العدّاد. | تُرجع قيمة منطقية. |
| `private int count(String key, Instant now)` | محاولات النافذة الحالية. | تُرجع 0 إن لم يوجد عدّاد أو انتهى. |
| `private void increment(String key, Instant now)` | تزيد العدّاد، وتبدأ نافذة جديدة إذا كان صفرًا. | `key`: مفتاح العدّاد. |

### `LoginThrottleFilter`

مرشّح يطبّق التقييد قبل فحص كلمة المرور.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `LoginThrottleFilter(LoginThrottle throttle)` | ينشئ المرشّح. | `throttle`: المقيّد. |
| `protected boolean shouldNotFilter(HttpServletRequest request)` | يحصر المرشّح في `POST /login`. | تُرجع `true` لغير ذلك. |
| `protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)` | تحسب المحاولة ثم تكمل السلسلة أو توجّه إلى `/login?locked`. | ترمي `ServletException` أو `IOException`. |

### `SecurityConfig`

إعدادات الأمان.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `PasswordEncoder passwordEncoder()` | توفّر مشفّر كلمات المرور. | تُرجع `LimitedPasswordEncoder`. |
| `UserDetailsService userDetailsService(DataStore store, AppProperties properties)` | تبحث عن الحساب بالبريد، وحسابات العرض معطّلة خارج وضع العرض. | الخدمة المُرجعة ترمي `UsernameNotFoundException` لحساب مجهول. |
| `SecurityFilterChain filterChain(HttpSecurity http, LoginThrottle throttle)` | تبني قواعد الوصول والدخول والخروج وترويسات الأمان والتقييد. | تُرجع السلسلة. ترمي `Exception` عند فشل البناء. |

## الحزمة `service`

### `AccountService`

إنشاء الحسابات والبحث عنها.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `AccountService(DataStore store, PasswordEncoder encoder, Clock clock)` | مُنشئ الخدمة. | المخزن والمشفّر والساعة. |
| `static String normalizeEmail(String email)` | تقص الفراغات وتحوّل إلى أحرف صغيرة. | تُرجع نصًا فارغًا لقيمة `null`. |
| `Customer register(String name, String email, String password)` | تسجّل عميلًا جديدًا. | ترمي `DuplicateCustomerException`، أو `IllegalArgumentException` لكلمة مرور مخالفة. |
| `Customer create(String name, String email, String password, Role role, boolean demo)` | تنشئ حسابًا، وفحص التكرار والإضافة في معاملة واحدة. | ترمي `DuplicateCustomerException` أو `IllegalArgumentException`. |
| `void ensureAdmin(String email, String password)` | تضمن وجود المدير بالبريد وكلمة المرور المضبوطين. | ترمي `IllegalStateException` لكلمة مرور مخالفة. |
| `Optional<Customer> findByEmail(String email)` | تبحث بالبريد. | تُرجع الحساب أو فراغًا. |
| `Optional<Customer> find(int id)` | تبحث بالرقم. | تُرجع الحساب أو فراغًا. |
| `List<Customer> all()` | كل الحسابات. | تُرجع قائمة. |

### `BookingError`

أسباب رفض عمليات الحجز، ولكل سبب رمز HTTP.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `BookingError(int status)` | يربط السبب برمز الحالة. | `status`: الرمز. |
| `int status()` | رمز الحالة. | تُرجع العدد. |
| `String messageKey()` | مفتاح رسالة الترجمة. | تُرجع `error.booking.` متبوعًا بالاسم. |

### `BookingException`

استثناء غير مفحوص عند مخالفة قاعدة حجز.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `BookingException(BookingError error)` | ينشئ الاستثناء. | `error`: السبب. |
| `BookingError error()` | السبب. | تُرجع `BookingError`. |

### `BookingRequest` و`Quote` و`SlotState`

`BookingRequest` سجل لطلب العميل، و`Quote` سجل للتسعيرة، و`SlotState` تعداد (`FREE`، `TAKEN`، `PAST`). لا دوال أو مُنشئات مكتوبة صراحةً.

### `BookingService`

قواعد الحجز: التحقق والتسعير والإنشاء والعرض والإلغاء.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `BookingService(DataStore store, Clock clock)` | مُنشئ الخدمة. | المخزن والساعة. |
| `LocalDate today()` | تاريخ اليوم. | تُرجع التاريخ. |
| `LocalDateTime now()` | الوقت الحالي. | تُرجع `LocalDateTime`. |
| `Pitch pitch(int id)` | ملعب من الدليل. | ترمي `BookingException` (`UNKNOWN_PITCH`). |
| `Quote quote(BookingRequest request)` | تتحقق من الملعب والتاريخ والبداية والمدة وعدم مضي الوقت والمعدات ثم تسعّر، دون فحص التوفر. | ترمي `BookingException`. |
| `Quote price(Pitch pitch, int hours, Map<String, Integer> selection)` | تسعّر الاختيار دون نظر إلى التاريخ ودون فحص المدة. | ترمي `BookingException` (`INVALID_EQUIPMENT` أو `INVALID_QUANTITY`). |
| `Reservation book(int customerId, BookingRequest request)` | تتحقق وتضيف الحجز تحت قفل حصري واحد. | تُرجع الحجز. ترمي `BookingException` (طلب خاطئ أو عميل مجهول أو بلوغ الحد أو وقت محجوز) أو `StoreException`. |
| `List<Slot> slots(int pitchId, LocalDate date)` | حالة كل ساعة بداية في اليوم. | تُرجع قائمة `Slot`. |
| `Optional<Reservation> visibleTo(int reservationId, int viewerId)` | الحجز إذا كان المشاهد مالكه أو مديرًا. | تُرجع الحجز أو فراغًا. |
| `List<Reservation> forCustomer(int customerId)` | حجوزات عميل، الأقدم أولًا. | تُرجع قائمة. |
| `List<Reservation> all()` | كل الحجوزات، الأحدث أولًا. | تُرجع قائمة. |
| `boolean canCancel(Reservation reservation, boolean admin)` | هل يمكن الإلغاء الآن: الحجز مؤكد، والفاعل مدير أو باقٍ ساعتان على الأقل. | تُرجع قيمة منطقية. |
| `Reservation cancel(int reservationId, int actorId)` | تلغي الحجز. | ترمي `BookingException` (`NOT_FOUND`، `ALREADY_CANCELLED`، `TOO_LATE`) أو `StoreException`. |

### `CalendarService`

ملف iCalendar لحجز واحد.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `CalendarService(Labels labels)` | مُنشئ الخدمة. | نصوص الترجمة. |
| `String ics(Reservation r, Locale locale)` | تنشئ تقويمًا بحدث واحد بتوقيت UTC. | تُرجع محتوى الملف. |
| `private static Instant instant(LocalDateTime time)` | تفسّر الوقت المحلي بتوقيت الرياض. | تُرجع `Instant`. |
| `static String escape(String value)` | تهرّب الرموز الخاصة في نص التقويم. | تُرجع النص. |
| `private static void line(StringBuilder out, String content)` | تضيف سطرًا وتطويه عند 75 بايتًا دون قطع حرف. | `out`: الناتج، `content`: السطر. |

### `ChartService`

رسوم SVG مضمّنة، تُعكس أفقيًا في العربية.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `ChartService(Labels labels)` | مُنشئ الخدمة. | نصوص الترجمة. |
| `private static boolean rtl(Locale locale)` | هل الاتجاه من اليمين. | تُرجع `true` للعربية. |
| `String revenue(Map<LocalDate, BigDecimal> data, Locale locale)` | رسم أعمدة للإيراد اليومي. | `data` غير فارغة. تُرجع SVG. |
| `String occupancy(List<ReportService.Occupancy> data, Locale locale)` | شريط إشغال لكل ملعب. | تُرجع SVG. |
| `String heatmap(int[][] data, Locale locale)` | خريطة حرارية للأيام والساعات. | تُرجع SVG. |
| `static double niceCeiling(double value)` | تقرّب الحد الأعلى للمحور. | تُرجع 100 للقيمة غير الموجبة. |

### `ChartService.Svg`

بانٍ داخلي صغير لرسم SVG.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Svg(int width, int height, boolean rtl, String title)` | يفتح عنصر `svg`. | الأبعاد والاتجاه والعنوان. |
| `private double x(double x, double w)` | تعكس الموضع الأفقي عند الحاجة. | تُرجع الحافة اليسرى للرسم. |
| `void rect(double x, double y, double w, double h, String css, String tooltip)` | تضيف مستطيلًا مع تلميح اختياري. | `tooltip` يقبل `null`. |
| `void line(double x1, double x2, double y)` | تضيف خط شبكة أفقيًا. | الإحداثيات. |
| `void text(double x, double y, String anchor, String value)` | تضيف نصًا وتقلب المحاذاة عند العكس. | `anchor`: `start` أو `middle` أو `end`. |
| `String end()` | تغلق العنصر. | تُرجع SVG كاملًا. |
| `private static String escape(String value)` | تهرّب نص HTML. | تُرجع النص. |

### `InvoiceService`

ترسم الفاتورة بـ Java2D (لتشكيل العربية) ثم تضعها صورةً في صفحة PDF بقياس A4.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `InvoiceService(Labels labels)` | مُنشئ الخدمة ويحمّل الخطوط. | يرمي `IllegalStateException` لخط مفقود أو تالف. |
| `private static Font load(String resource)` | تحمّل خطًا من الموارد. | ترمي `IllegalStateException` أو `UncheckedIOException`. |
| `byte[] pdf(Reservation reservation, Locale locale, String verificationText)` | تنشئ ملف PDF من صفحة واحدة. | `verificationText`: محتوى QR. ترمي `UncheckedIOException`. |
| `BufferedImage render(Reservation r, Locale locale, String verificationText)` | ترسم صورة الفاتورة. | تُرجع الصورة. |

### `InvoiceService.Page`

صنف داخلي يموضع النص من بداية السطر أو نهايته حسب اتجاه القراءة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Page(Graphics2D g, boolean rtl)` | يغلّف سطح الرسم. | `rtl`: من اليمين. |
| `void start(String text, int offset, int y, int size, boolean strong, Color color)` | ترسم نصًا من بداية السطر. | النص والإزاحة والموضع والحجم والسمك واللون. |
| `void end(String text, int offset, int y, int size, boolean strong, Color color)` | ترسم نصًا من نهاية السطر. | النص والإزاحة والموضع والحجم والسمك واللون. |
| `void cell(String text, int offset, int y, int size, boolean strong, Color color, boolean fromEnd, boolean forceLeftToRight, int maxWidth)` | ترسم نصًا وتصغّر الخط حتى يتسع (بحد أدنى 12). | `fromEnd`: من النهاية، `forceLeftToRight`: فرض الاتجاه، `maxWidth`: العرض المتاح. |
| `void center(String text, int y, int size, Color color)` | ترسم نصًا في الوسط. | النص والموضع والحجم واللون. |
| `private TextLayout layout(String text, int size, boolean strong, boolean forceLeftToRight, FontRenderContext context)` | تجهّز تخطيط النص مع خط بديل للأحرف المفقودة. | تُرجع `TextLayout`. |
| `void rule(int y)` | خط فاصل أفقي. | `y`: الموضع. |
| `void band(int y, int height, Color color)` | شريط ملوّن بزوايا دائرية. | الموضع والارتفاع واللون. |

### `Labels`

النصوص المترجمة والتنسيقات المشتركة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Labels(MessageSource messages)` | مُنشئ المكوّن. | مصدر الرسائل. |
| `String text(Locale locale, String key, Object... args)` | رسالة مترجمة. | ترمي `NoSuchMessageException` لمفتاح مجهول. |
| `String pitch(Locale locale, Pitch pitch)` | اسم الملعب. | تُرجع نصًا. |
| `String equipment(Locale locale, String code)` | اسم المعدة. | تُرجع الرمز إن لم توجد ترجمة. |
| `String rentals(Locale locale, List<Equipment> items)` | قائمة المعدات وكمياتها. | تُرجع نصًا. |
| `String money(Locale locale, BigDecimal amount)` | تنسيق المبلغ. | تُرجع نصًا. |
| `String date(Locale locale, LocalDate date, String pattern)` | تنسيق تاريخ بأرقام غربية. | `pattern`: نمط التنسيق. |
| `String longDate(Locale locale, LocalDate date)` | تاريخ مطوّل. | تُرجع نصًا. |
| `static String hour(int hour)` | تنسيق `HH:00`، و24 تصبح `00:00`. | تُرجع نصًا. |
| `static String range(int start, int end)` | مدى ساعات. | تُرجع نصًا. |

### `PasswordPolicy`

كلمة المرور 10 أحرف على الأقل و72 بايتًا على الأكثر.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `private PasswordPolicy()` | يمنع الإنشاء. | لا معاملات. |
| `static boolean longEnough(String password)` | فحص الحد الأدنى. | تُرجع `false` لقيمة `null`. |
| `static boolean shortEnough(String password)` | فحص الحد الأعلى بالبايت. | تُرجع `false` لقيمة `null`. |
| `static boolean valid(String password)` | الفحصان معًا. | تُرجع قيمة منطقية. |

### `QrCodes`

توليد رموز QR.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `private QrCodes()` | يمنع الإنشاء. | لا معاملات. |
| `static BufferedImage image(String text, int size)` | صورة QR بالأبيض والأسود. | ترمي `IllegalStateException` إن تعذر الترميز. |
| `static byte[] png(String text, int size)` | رمز QR بصيغة PNG. | ترمي `IllegalStateException` أو `UncheckedIOException`. |

### `ReportService`

تقارير الفترة: المجاميع للحجوزات المؤكدة، وقائمة الصفوف تشمل الملغاة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `ReportService(DataStore store, Labels labels)` | مُنشئ الخدمة. | المخزن والترجمة. |
| `Report report(LocalDate from, LocalDate to)` | تحسب التقرير وتصحّح الفترة (حتى 92 يومًا). | تُرجع `Report`. |
| `String csv(Report report, Locale locale)` | تصدّر الصفوف بصيغة CSV مع علامة BOM. | تُرجع النص. |
| `private static void row(StringBuilder out, String... cells)` | تضيف سطر CSV. | `cells`: الخلايا. |
| `static String cell(String value)` | تقتبس القيمة وتعطّل صيغ الجداول. | تُرجع الخلية. |

### `ReportService.Occupancy` و`ReportService.Report`

سجلّان لإشغال ملعب ولنتيجة التقرير.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `int percent()` | في `Occupancy`: نسبة الإشغال المقرّبة. | تُرجع 0 إن لم توجد ساعات متاحة. |

### `Slot`

ساعة بداية وحالتها.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `boolean free()` | هل يمكن اختيارها. | تُرجع قيمة منطقية. |

### `TicketSigner`

يصدر ويتحقق من تذاكر بالشكل `T1.reservationId.signature` بتوقيع HMAC-SHA256.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `TicketSigner(String secret, DataStore store)` | ينشئ الموقّع. | المفتاح والمخزن. |
| `String token(Reservation reservation)` | رمز تذكرة الحجز. | تُرجع الرمز. |
| `Optional<Reservation> verify(String token)` | الحجز إذا صحّ التوقيع، وفحص الحالة على المستدعي. | تُرجع فراغًا لرمز خاطئ أو `null`. |
| `private String signature(Reservation r)` | توقّع رقم الحجز ورقم العميل ووقت الإنشاء. | ترمي `IllegalStateException` إن غابت الخوارزمية. |

## الحزمة `store`

### `AtomicFileWriter`

يكتب ملفًا مؤقتًا ويثبّته على القرص ثم يعيد تسميته فوق الهدف.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `void write(Path target, byte[] content)` | تستبدل محتوى الملف ذرّيًا. | ترمي `IOException` عند الفشل أو عدم دعم التسمية الذرّية. |
| `private static void forceDirectory(Path dir)` | تحاول تثبيت المجلد على القرص وتتجاهل الفشل. | `dir`: المجلد. |

### `Catalog`

دليل الملاعب والمعدات.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `static Catalog seed()` | الدليل الافتراضي. | تُرجع `Catalog`. |
| `Optional<Pitch> pitch(int id)` | ملعب بالرقم. | تُرجع الملعب أو فراغًا. |
| `List<EquipmentOffer> equipmentFor(Sport sport)` | معدات رياضة معيّنة. | تُرجع قائمة. |

### `DataStore`

البيانات في الذاكرة ومنسوخة في ملفات JSON تحت قفل قراءة وكتابة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `DataStore(Path directory)` | يفتح المخزن بالكاتب الذرّي. | يرمي `StoreException`. |
| `DataStore(Path directory, FileWriter writer)` | يفتح المخزن ويحمّل الملفات. | يرمي `StoreException`. |
| `Catalog catalog()` | الدليل. | تُرجع `Catalog`. |
| `<T> T read(Function<View, T> action)` | قراءة تحت قفل مشترك. | تُرجع نتيجة `action`. |
| `<T> T write(Function<Transaction, T> action)` | تغيير تحت قفل حصري، ولملف واحد فقط. | ترمي `IllegalStateException` عند تعديل ملفين، و`StoreException` عند فشل الحفظ. |
| `private <T> Optional<T> load(String name, Class<T> type)` | تقرأ ملف بيانات. | تُرجع فراغًا إن لم يوجد. ترمي `StoreException`. |
| `private StoreException corrupt(String name, Throwable cause)` | تبني استثناء الملف التالف. | تُرجع الاستثناء. |
| `private static void check(boolean condition, String message)` | تتحقق من شرط. | ترمي `IllegalArgumentException`. |
| `private Catalog loadCatalog()` | تحمّل الدليل أو تكتب الافتراضي. | ترمي `StoreException`. |
| `private LinkedList<Customer> loadCustomers()` | تحمّل العملاء وترفض التكرار. | ترمي `StoreException`. |
| `private LinkedList<Reservation> loadReservations()` | تحمّل الحجوزات وتربطها وترفض التداخل. | ترمي `StoreException`. |
| `private void persist(String name, Object content)` | تحوّل إلى JSON وتحفظ. | ترمي `StoreException`. |
| `private static Records.CatalogFile toFile(Catalog catalog)` | تحوّل الدليل إلى شكل التخزين. | تُرجع محتوى الملف. |
| `private static Records.CustomersFile toFile(LinkedList<Customer> list)` | تحوّل العملاء إلى شكل التخزين. | تُرجع محتوى الملف. |
| `private static Records.ReservationsFile toReservationsFile(LinkedList<Reservation> list)` | تحوّل الحجوزات إلى شكل التخزين. | تُرجع محتوى الملف. |

### `DataStore.View`

قراءة للبيانات كما كانت عند أخذ القفل.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `View(LinkedList<Customer> customers, LinkedList<Reservation> reservations)` | ينشئ العرض. | القائمتان. |
| `List<Customer> customers()` | كل العملاء. | تُرجع نسخة غير قابلة للتعديل. |
| `List<Reservation> reservations()` | كل الحجوزات. | تُرجع نسخة غير قابلة للتعديل. |
| `Optional<Customer> customer(int id)` | عميل بالرقم. | تُرجع العميل أو فراغًا. |
| `Optional<Customer> customerByEmail(String email)` | عميل بالبريد، والمقارنة بمفتاح `Customer.emailKey` دون حساسية لحالة الأحرف. | تُرجع العميل أو فراغًا. |
| `Optional<Reservation> reservation(int id)` | حجز بالرقم. | تُرجع الحجز أو فراغًا. |

### `DataStore.Transaction`

عرض يستطيع تجهيز تغييرات على نسخ من القوائم.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Transaction(LinkedList<Customer> customers, LinkedList<Reservation> reservations)` | يبدأ معاملة. | القائمتان. |
| `int nextCustomerId()` | رقم العميل التالي حسب بيانات بداية المعاملة. | تبدأ الأرقام من 1. |
| `int nextReservationId()` | رقم الحجز التالي حسب بيانات بداية المعاملة. | تبدأ الأرقام من 1001. |
| `void save(Customer customer)` | تضيف عميلًا أو تستبدله. | `customer`: العميل. |
| `void save(Reservation reservation)` | تضيف حجزًا أو تستبدله. | `reservation`: الحجز. |
| `void saveAll(List<Reservation> items)` | تضيف أو تستبدل عدة حجوزات دون فحص التداخل. | `items`: الحجوزات. |
| `private static <T> void upsert(LinkedList<T> list, T item, Predicate<T> same)` | تستبدل أول عنصر مطابق أو تضيف. | `same`: شرط المطابقة. |

### `EquipmentOffer`

سجل لمعدة معروضة (`code`، `sport`، `hourlyRate`) دون دوال مكتوبة.

### `FileWriter`

واجهة استبدال محتوى ملف في خطوة واحدة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `void write(Path target, byte[] content)` | تكتب المحتوى. | ترمي `IOException`. |

### `Records`

أشكال البيانات المخزّنة: `CatalogFile` و`PitchRecord` و`EquipmentRecord` و`CustomersFile` و`CustomerRecord` و`ReservationsFile` و`ReservationRecord` و`RentalRecord`، وهي سجلات دون دوال مكتوبة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `private Records()` | يمنع الإنشاء. | لا معاملات. |

### `StoreException`

استثناء غير مفحوص لفشل التحميل أو الحفظ.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `StoreException(String message, Throwable cause)` | ينشئه مع السبب. | الوصف والسبب. |
| `StoreException(String message)` | ينشئه دون سبب. | الوصف. |

## الحزمة `web`

### `AdminController`

صفحات الإدارة تحت `/admin` للمدير فقط. التعداد `Verdict` يمثّل نتيجة التحقق: `VALID` و`CANCELLED` و`EXPIRED` و`INVALID`.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `AdminController(BookingService bookings, AccountService accounts, ReportService reports, ChartService charts, TicketSigner signer)` | مُنشئ المتحكّم. | الخدمات المطلوبة. |
| `String dashboard(Model model)` | `GET /admin`: لوحة المعلومات. | تُرجع اسم الصفحة. |
| `String reservations(String show, Model model)` | `GET /admin/reservations`: قائمة الحجوزات. | `show`: `upcoming` أو `all` أو `cancelled`. |
| `String cancel(int id, AppUser user)` | `POST /admin/reservations/{id}/cancel`: إلغاء حجز. | تُرجع إعادة توجيه. ترمي `ResponseStatusException` 404. |
| `String report(String from, String to, Locale locale, Model model)` | `GET /admin/reports`: التقارير والرسوم. | `from` و`to` اختياريان. |
| `ResponseEntity<byte[]> csv(String from, String to, Locale locale)` | `GET /admin/reports.csv`: تنزيل CSV. | تُرجع الملف. |
| `private ReportService.Report range(String from, String to)` | تقرير الفترة، وافتراضيًا 30 يومًا. | تُرجع التقرير. |
| `private static LocalDate parse(String text, LocalDate fallback)` | تقرأ تاريخًا بتساهل. | تُرجع `fallback` لقيمة خاطئة أو خارج 2000 إلى 2100. |
| `String verify(String token, Model model, HttpServletResponse response)` | `GET /admin/verify`: التحقق من تذكرة. | `token`: الرمز أو رابط التحقق. |
| `String customers(Model model)` | `GET /admin/customers`: الحسابات وعدد حجوزاتها المؤكدة. | تُرجع اسم الصفحة. |

### `AuthController`

صفحتا الدخول والتسجيل. معالجة `POST /login` و`POST /logout` يقوم بها Spring Security.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `AuthController(AccountService accounts)` | مُنشئ المتحكّم. | خدمة الحسابات. |
| `String login(Model model)` | `GET /login`: نموذج الدخول. | تُرجع اسم الصفحة. |
| `String registerPage(RegisterForm form)` | `GET /register`: نموذج التسجيل. | `form`: النموذج. |
| `String register(RegisterForm form, BindingResult errors, Model model)` | `POST /register`: التحقق وإنشاء الحساب، وعند الرفض تعود مبدّلات اللغة والمظهر إلى `/register`. | تُرجع إعادة توجيه أو النموذج بأخطائه. |

### `BookController`

صفحات الحجز. السجلات `QuoteAnswer` و`Option` و`Day` تحمل جواب التسعير وخيار المعدة ويومًا من شريط الأيام مع رابطه.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `BookController(BookingService bookings, DataStore store, Labels labels)` | مُنشئ المتحكّم. | الخدمة والمخزن والترجمة. |
| `String pitches(Model model)` | `GET /book`: قائمة الملاعب. | تُرجع اسم الصفحة. |
| `String choose(int pitchId, Map<String, String> params, Model model)` | `GET /book/{pitchId}`: اختيار الوقت والمعدات. | ترمي 404 لملعب مجهول. |
| `String book(int pitchId, Map<String, String> params, AppUser user, Model model, HttpServletResponse response)` | `POST /book/{pitchId}`: تأكيد الحجز أو معاينته، والصفحة المعاد عرضها تعود بالاختيار نفسه بعد تبديل اللغة أو المظهر. | تُرجع إعادة توجيه أو الصفحة بالخطأ. ترمي 404 لملعب مجهول. |
| `QuoteAnswer quote(int pitchId, Map<String, String> params, Locale locale)` | `GET /book/{pitchId}/quote`: السعر والتحذير بصيغة JSON. | ترمي 404 لملعب مجهول. |
| `private Pitch pitch(int id)` | ملعب أو 404. | ترمي `ResponseStatusException`. |
| `private static int clampHours(int hours)` | تحصر المدة بين 1 و4. | تُرجع العدد. |
| `private BookingRequest request(int pitchId, Map<String, String> params)` | تقرأ النموذج بتساهل. | تُرجع الطلب. |
| `private static int number(String text, int fallback)` | تقرأ عددًا. | تُرجع `fallback` عند الفشل. |
| `private static LocalDate date(String text)` | تقرأ تاريخًا. | تُرجع `null` عند الفشل. |
| `private static String address(int pitchId, LocalDate date, int start, int hours, List<Option> options)` | تبني عنوان صفحة الحجز لاختيار متحقَّق منه، وتُسقط البداية السالبة. | تُرجع المسار والاستعلام مرمّزين. |
| `private String page(Pitch pitch, Map<String, String> params, Model model, BookingError error)` | تملأ بيانات صفحة الحجز، ومنها روابط الأيام التي تحمل الاختيار. | `error` يقبل `null`. تُرجع عنوان الصفحة بالاختيار نفسه. |

### `CookieLanguageResolver`

يحدد اللغة من ملف تعريف الارتباط، والعربية افتراضيًا.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Locale resolveLocale(HttpServletRequest request)` | لغة الطلب. | تُرجع `Locale`. |
| `void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale)` | تحفظ اللغة. | `locale`: اللغة. |

### `Fmt`

تنسيقات الطلب لاستعمالها في القوالب.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `Fmt(Labels labels, Locale locale)` | ينشئ المساعد. | الترجمة واللغة. |
| `String pitch(Pitch pitch)` | اسم الملعب. | تُرجع نصًا. |
| `String equipment(String code)` | اسم المعدة. | تُرجع نصًا. |
| `String rentals(List<Equipment> items)` | قائمة المعدات. | تُرجع نصًا. |
| `String money(BigDecimal amount)` | المبلغ. | تُرجع نصًا. |
| `String longDate(LocalDate date)` | تاريخ مطوّل. | تُرجع نصًا. |
| `String shortDate(LocalDate date)` | تاريخ مختصر. | تُرجع نصًا. |
| `String weekday(LocalDate date)` | اسم اليوم المختصر. | تُرجع نصًا. |
| `String month(LocalDate date)` | اسم الشهر المختصر. | تُرجع نصًا. |
| `String joined(Instant instant)` | تاريخ لحظة بتوقيت الرياض. | تُرجع نصًا. |
| `String hour(int hour)` | تنسيق ساعة. | تُرجع نصًا. |
| `String range(int start, int end)` | مدى ساعات. | تُرجع نصًا. |

### `HomeController`

جذر الموقع.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `String home()` | `GET /`: توجيه إلى `/book`. | تُرجع إعادة التوجيه. |

### `PageModel`

يضيف ما تحتاجه كل صفحة.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `PageModel(Labels labels, AppProperties properties)` | ينشئ المعترض. | الترجمة والإعدادات. |
| `void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView view)` | تضيف اللغة والاتجاه والمظهر والمستخدم ورابط العودة وغيرها، وتتجاهل إعادة التوجيه. رابط العودة لصفحة `GET` هو عنوانها، ولغيرها ما يحدده المتحكّم في `back`، وإلا `/`. | `view` يقبل `null`. |

### `Preferences`

تفضيلا اللغة والمظهر في ملفات تعريف الارتباط.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `private Preferences()` | يمنع الإنشاء. | لا معاملات. |
| `static String read(HttpServletRequest request, String name, Set<String> allowed, String fallback)` | تقرأ تفضيلًا. | تُرجع `fallback` إن غاب أو لم يُقبل. |
| `static void store(HttpServletRequest request, HttpServletResponse response, String name, String value)` | تحفظ تفضيلًا لسنة. | الاسم والقيمة. |

### `PrefsController`

تغيير التفضيلات.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `String change(String lang, String theme, String back, HttpServletRequest request, HttpServletResponse response)` | `GET /prefs`: تحفظ القيم المقبولة وتعود. | `lang` و`theme` و`back` اختيارية. |
| `static String localPath(String back)` | تقبل مسارًا محليًا فقط. | تُرجع `/` لغير ذلك. |

### `RegisterForm`

حقول نموذج التسجيل وقواعدها.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `String getName()` | الاسم. | تُرجع الاسم. |
| `void setName(String name)` | تضبط الاسم. | `name`: الاسم. |
| `String getEmail()` | البريد. | تُرجع البريد. |
| `void setEmail(String email)` | تضبط البريد بعد قص الفراغات. | `null` يصبح فارغًا. |
| `String getPassword()` | كلمة المرور. | تُرجعها. |
| `void setPassword(String password)` | تضبط كلمة المرور. | `password`: كلمة المرور. |

### `TicketController`

صفحات الحجوزات وتنزيلاتها، وما لا يحق للمستخدم رؤيته يعامل كغير موجود (404).

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `TicketController(BookingService bookings, InvoiceService invoices, CalendarService calendar, VerificationLinks links)` | مُنشئ المتحكّم. | الخدمات. |
| `String list(AppUser user, Model model)` | `GET /tickets`: القادمة والسابقة. | تُرجع اسم الصفحة. |
| `String show(int id, AppUser user, Model model)` | `GET /tickets/{id}`: تذكرة واحدة. | ترمي 404. |
| `ResponseEntity<byte[]> qr(int id, AppUser user)` | `GET /tickets/{id}/qr.png`: صورة QR. | ترمي 404. |
| `ResponseEntity<byte[]> invoice(int id, AppUser user, Locale locale)` | `GET /tickets/{id}/invoice.pdf`: الفاتورة. | ترمي 404. |
| `ResponseEntity<byte[]> calendar(int id, AppUser user, Locale locale)` | `GET /tickets/{id}/calendar.ics`: ملف التقويم. | ترمي 404. |
| `String cancel(int id, AppUser user, Model model, HttpServletResponse response)` | `POST /tickets/{id}/cancel`: إلغاء الحجز. | تُرجع توجيهًا أو الصفحة بالخطأ. ترمي 404. |
| `private Reservation find(int id, AppUser user)` | حجز مسموح برؤيته. | ترمي 404. |
| `private static ResponseEntity<byte[]> download(String name, MediaType type, byte[] body)` | استجابة تنزيل. | الاسم والنوع والمحتوى. |

### `VerificationLinks`

العنوان المضمّن في رمز QR.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `VerificationLinks(TicketSigner signer, AppProperties properties)` | ينشئ المكوّن. | الموقّع والإعدادات. |
| `String token(Reservation reservation)` | الرمز الموقّع. | تُرجع الرمز. |
| `String url(Reservation reservation)` | رابط التحقق، من العنوان المضبوط أو من الطلب الحالي. | تُرجع الرابط. |

### `WebConfig`

إعداد طبقة الويب.

| الدالة | ماذا تفعل | المعاملات والإرجاع والاستثناءات |
| --- | --- | --- |
| `WebConfig(Labels labels, AppProperties properties)` | ينشئ الإعداد. | الترجمة والإعدادات. |
| `LocaleResolver localeResolver()` | محدد اللغة. | تُرجع `CookieLanguageResolver`. |
| `void addInterceptors(InterceptorRegistry registry)` | تسجّل `PageModel`. | `registry`: السجل. |

## دوال JavaScript

### `static/js/app.js`

تحسينات للصفحات.

| الدالة | ماذا تفعل | المعاملات والإرجاع |
| --- | --- | --- |
| `(() => {...})()` | تُنفّذ فورًا وتغلّف كل ما يلي. | لا معاملات. |
| `catch(() => {})` | تتجاهل فشل تسجيل عامل الخدمة. | لا معاملات. |
| `forEach((form) => {...})` | تربط التأكيد بكل نموذج يحمل `data-confirm`. | `form`: النموذج. |
| `submit: (event) => {...}` | تمنع الإرسال إذا رُفض التأكيد. | `event`: حدث الإرسال. |
| `change: async () => {...}` | تطلب السعر من الخادم وتعرضه مع التحذير، وتتجاهل الردود القديمة أو الفاشلة. | تُرجع `Promise`. |
| `carrySelection()` | تنسخ وقت البداية والمدة والمعدات المختارة إلى روابط الأيام، عند كل تغيير وعند العودة إلى الصفحة. | لا معاملات. |
| `forEach((link) => {...})` و`forEach((value, name) => {...})` | تحدّث رابط كل يوم بقيم النموذج. | `link`: الرابط، `value` و`name`: حقل النموذج. |
| `store.get()` | هل أُغلق تلميح التثبيت. | تُرجع القيمة المخزّنة أو `null`. |
| `store.set()` | تتذكر إغلاق التلميح وتتجاهل فشل التخزين. | لا معاملات. |
| `click: () => {...}` | تخفي التلميح وتحفظ الاختيار. | لا معاملات. |

### `static/sw.js`

عامل الخدمة: يخزّن الملفات العامة الثابتة فقط.

| الدالة | ماذا تفعل | المعاملات والإرجاع |
| --- | --- | --- |
| `install: (event) => {...}` | تخزّن صفحة عدم الاتصال وملفاتها مسبقًا. | `event`: حدث التثبيت. |
| `then((cache) => cache.addAll(PRECACHE))` | تضيف الملفات إلى الذاكرة المؤقتة. | `cache`: الذاكرة. |
| `then(() => self.skipWaiting())` | تفعّل العامل دون انتظار. | تُرجع `Promise`. |
| `activate: (event) => {...}` | تحذف الذاكرات القديمة وتتولى الصفحات. | `event`: حدث التفعيل. |
| `then((names) => ...)` | تنتظر حذف كل الذاكرات غير الحالية. | `names`: الأسماء. |
| `filter((n) => n !== CACHE)` | تختار الأسماء المخالفة للحالية. | تُرجع قيمة منطقية. |
| `map((n) => caches.delete(n))` | تحذف ذاكرة. | تُرجع `Promise`. |
| `then(() => self.clients.claim())` | تتولى الصفحات المفتوحة. | تُرجع `Promise`. |
| `fetch: (event) => {...}` | تعالج طلبات `GET` من الأصل نفسه: الصفحات من الشبكة، والملفات الثابتة من الشبكة ثم الذاكرة. | `event`: حدث الطلب. |
| `catch(() => caches.match('/offline.html'))` | تعرض صفحة عدم الاتصال عند فشل التنقل. | تُرجع الاستجابة المخزّنة. |
| `then((response) => {...})` | تخزّن نسخة من الاستجابة الناجحة غير المعاد توجيهها. | `response`: الاستجابة، وتُرجعها. |
| `then((cache) => cache.put(request, copy))` | تكتب النسخة في الذاكرة. | `cache`: الذاكرة. |
| `catch(() => caches.match(request))` | تُرجع النسخة المخزّنة عند فشل الشبكة. | تُرجع استجابة أو `undefined`. |
