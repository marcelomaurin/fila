# مشروع Fila

**اللغات:** [Português](README.MD) · [English](README_EN.md) · [Español](README_ES.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · [Deutsch](README_DE.md) · [Русский](README_RU.md) · [日本語](README_JA.md) · [中文](README_ZH.md) · العربية · [हिन्दी](README_HI.md)

نظام لإدارة طوابير الانتظار يتولى إصدار التذاكر والنداء على الأرقام وعرضها على شاشة العرض، ومطوَّر أساسًا باستخدام **Lazarus / Free Pascal**.

صُمم المشروع لخدمة العملاء عند الشبابيك ومكاتب الاستقبال والجهات الحكومية ومراكز الخدمة والمنشآت الصحية والمدارس والعيادات، وأي مكان يحتاج إلى إصدار رقم انتظار وتنظيم ترتيب النداء وعرضه على شاشة.

موقع المشروع: http://maurinsoft.com.br/index.php/projeto-fila/

فيديو توضيحي:

[![عرض توضيحي لمشروع Fila](https://img.youtube.com/vi/wPoVD_J6qp4/0.jpg)](https://www.youtube.com/watch?v=wPoVD_J6qp4)

---

## نظرة عامة

يتكوّن **مشروع Fila** من عدة وحدات مستقلة تعمل معًا عبر الشبكة المحلية وملفات الإعداد.

الفكرة الأساسية بسيطة:

1. يسحب المستخدم رقمًا من وحدة **Fila**؛
2. يدخل الرقم إلى قائمة الانتظار؛
3. يستخدم الموظف وحدة **Guichê** (الشباك) لنداء الرقم التالي؛
4. تُعيد وحدة **Fila** الرقم الذي تم نداؤه؛
5. يرسل **Guichê** النداء إلى **PainelDesk**؛
6. تعرض الشاشة الرقم والشباك وتحتفظ بسجل مرئي لآخر النداءات؛
7. تسجّل وحدة **Fila** الإصدار والنداء وحالة الرقم في `fila.db` (SQLite)، مع الإبقاء على ملفات TXT للتوافق؛
8. يمكن أن تمر الخدمة بالحالات **CHAMADA → EM_ATENDIMENTO → FINALIZADA** (تم النداء ← قيد الخدمة ← مكتملة)، أو تنتهي بحالة **AUSENTE/CANCELADA** (غائب/ملغاة)؛
9. تعرض لوحة **web-admin** المؤشرات وتتيح إجراءات إدارية؛
10. يمكن اختياريًا الاستمرار في استخدام وحدة **Contador** كتكامل خارجي.

---

## توثيق الوحدات

لكل وحدة توثيقها الخاص (باللغة البرتغالية):

| الوحدة | التوثيق | الوظيفة الرئيسية |
|---|---|---|
| Fila | [Fila/README.md](Fila/README.md) | خادم إصدار الأرقام والتحكم في الطوابير |
| Guichê | [Guiche/README.md](Guiche/README.md) | محطة الموظف لنداء الأرقام |
| PainelDesk | [PainelDesk/README.md](PainelDesk/README.md) | شاشة سطح مكتب عبر TCP لعرض الأرقام المنادى عليها |
| Contador | [Contador/README.md](Contador/README.md) | برنامج مساعد لتسجيل النداءات في SQLite |
| PainelAndroid | [PainelAndroid/README.md](PainelAndroid/README.md) | شاشة عرض لتلفاز Android الذكي / صندوق التلفاز |
| Web Admin | [web-admin/README.md](web-admin/README.md) | المؤشرات والسجل والإجراءات الإدارية |

دليل المستخدم (التثبيت، الاستخدام الأول، التشغيل اليومي، وحل المشكلات، باللغة البرتغالية): [docs/README.md](docs/README.md).

---

## دعم اللغات

تدعم التطبيقات (Fila وGuichê وPainelDesk وContador وPainelAndroid) وبرامج التثبيت على Windows عشر لغات، و**البرتغالية هي اللغة الافتراضية**:

| الرمز | اللغة |
|---|---|
| `pt` | Português (افتراضية) |
| `en` | English |
| `es` | Español |
| `fr` | Français |
| `de` | Deutsch |
| `ru` | Русский |
| `ja` | 日本語 |
| `zh` | 中文 (简体) |
| `ar` | العربية |
| `hi` | हिन्दी |

- تُختار اللغة في برنامج التثبيت (Inno Setup) ويمكن تغييرها لاحقًا من شاشة الإعدادات في التطبيقات ذات الواجهة الرسومية.
- يُحفظ الاختيار في `idioma.cfg` (السطر `IDIOMA=<الرمز>`) وفي سجل Windows تحت `HKCU\Software\Maurinsoft\Fila\Language`.
- ترتيب القراءة: `idioma.cfg` الخاص بالمستخدم ← `idioma.cfg` في مجلد التطبيق ← سجل HKCU ← سجل HKLM ← `pt`.
- توجد الترجمات في المجلد `lang/` (`<الرمز>.lang`، النص الأصلي والترجمة مفصولان بعلامة TAB)؛ والمنطق البرمجي في `shared/uIdioma.pas` و`shared/uIdiomaCore.pas`.
- يستخدم PainelAndroid موارد `values-<الرمز>/strings.xml` ويتيح تغيير اللغة من الإعدادات.

هذا التوثيق متوفر أيضًا باللغة الإيطالية؛ أما واجهة التطبيقات فلم تُترجم إلى الإيطالية بعد.

---

## البنية العامة

```text
+-------------------+          TCP 8095            +-------------------+
|      Guichê       |  ------------------------->  |       Fila        |
| operator desk     |   requests next ticket       |  server/issuer    |
+-------------------+                              +-------------------+
          |
          | TCP 8196
          | sends called ticket
          v
+-------------------+
|    PainelDesk     |
|   call display    |
+-------------------+

Optional:

+-------------------+
|     Contador      |
|  records call     |
|  in SQLite        |
+-------------------+
```

---

## وحدات النظام

### Fila

وحدة **Fila** هي نواة النظام.

تتيح إعداد ما يصل إلى خمسة طوابير، وإصدار التذاكر، والتحكم في الترقيم، وحفظ قائمة الأرقام المنتظرة، والاستماع إلى الشبابيك على المنفذ `8095`، وتوفير معلومات شاشة العرض على المنفذ `8096`.

منذ إعادة هيكلة النواة، تحتفظ Fila أيضًا بقاعدة بيانات `fila.db` في مجلد إعدادات المستخدم، تُسجَّل فيها عمليات الإصدار والنداء وبدء الخدمة وانتهائها والغياب والإلغاء وسجل الأحداث. وما زالت الملفات من `list01.txt` إلى `list05.txt` تُكتب كآلية للتوافق والاستعادة.

كما تحسب النواة عدد المنتظرين، والنداءات المعلّقة، والخدمات الجارية، والأرقام المكتملة/الغائبة/الملغاة خلال اليوم، ومتوسط وقت الانتظار، ومتوسط وقت الخدمة.

وتجمع أيضًا إعدادات مثل اسم الجهة، والموقع، ونوع الطابعة وطرازها، ونوع الورق، والصورة، والنطق الصوتي، وشاشة العرض، والخط، وإعادة الضبط المجدولة، والتكامل الخارجي عبر برنامج تنفيذي.

![Fila](img/fila.png)

---

### Guichê

يستخدم الموظف وحدة **Guichê** (الشباك).

تتصل بخادم Fila، وتنادي على الرقم التالي في الطابور، وتحتفظ بسجل محلي، وتتيح إعادة النداء على رقم، وترسل الرقم المنادى عليه إلى ما يصل إلى ثلاث شاشات عرض مُعدّة.

![Guichê](img/Guiche.png)

---

### PainelDesk

**PainelDesk** هو شاشة العرض المكتبية للنظام.

يستمع إلى نداءات TCP على المنفذ `8196`، ويحلل رسائل النداء، ويعرض الرقم الحالي والشباك، ويحتفظ بسجل مرئي صغير، ويُصدر تنبيهًا صوتيًا، ويمكنه نطق الرقم باستخدام وحدة النطق المساعدة.

ويحتوي أيضًا على مساحة إعلانية تُنزّل الصور من عنوان URL مُعدّ مسبقًا.

![شاشة سطح المكتب](img/paineldesktop.png)

---

### Contador

**Contador** أداة تعمل من سطر الأوامر.

تستقبل المعاملات من سطر الأوامر وتكتب السجلات في الجدول `registro` في قاعدة بيانات SQLite. ويمكن استخدامها كتكامل خارجي لـ Fila لحفظ أحداث النداء.

مثال توضيحي:

```text
contador.exe 3 A015 2
```

في هذا المثال:

- `3` هو رقم الشباك؛
- `A015` هو رقم التذكرة؛
- `2` هو نوع الحدث.

---

## منافذ الاتصال

| المنفذ | المصدر | الوجهة | الاستخدام |
|---:|---|---|---|
| `8095` | Guichê | Fila | طلب الرقم التالي |
| `8096` | شاشة العرض/العميل | Fila | استعلام/إرسال معلومات شاشة العرض في وحدة Fila |
| `8196` | Guichê | PainelDesk | إرسال الرقم المنادى عليه إلى الشاشة |
| `8097` | جهاز لوحي | Fila | شاشة لمس عن بُعد لسحب رقم |

في بيئة التشغيل الفعلية يجب فتح هذه المنافذ في جدار الحماية.

---

## سير العمل

```text
User taps/clicks the Fila terminal
        ↓
Fila generates the next ticket of the selected type
        ↓
Fila prints the ticket
        ↓
Ticket is added to the list of the corresponding queue
        ↓
Attendant presses the queue button in Guichê
        ↓
Guichê sends a request to Fila on port 8095
        ↓
Fila removes the first ticket from the list and returns it to Guichê
        ↓
status = CHAMADA (called)
        ↓
Guichê shows the called ticket and records it in the history
        ↓
optional: INICIAR → EM_ATENDIMENTO (in service)
        ↓
FINALIZAR → FINALIZADA (finished)
or AUSENTE (absent) / CANCELADA (cancelled)
        ↓
Guichê sends the call to PainelDesk on port 8196
        ↓
PainelDesk shows ticket and desk, blinks, plays a sound and can speak the call
        ↓
Optionally, Contador records the call in SQLite
```

بالترتيب: يلمس المستخدم شاشة Fila، فتُنشئ Fila الرقم التالي وتطبع التذكرة وتضيفه إلى قائمة الطابور المناسب. يضغط الموظف زر الطابور في Guichê، فيُرسل Guichê طلبًا إلى Fila عبر المنفذ 8095، وتُعيد Fila أول رقم في القائمة (الحالة CHAMADA). يعرض Guichê الرقم ويسجّله، ويمكن بعد ذلك بدء الخدمة ثم إنهاؤها، أو تسجيل الغياب أو الإلغاء. يُرسل Guichê النداء إلى PainelDesk عبر المنفذ 8196، فيعرض الرقم والشباك ويومض ويُصدر صوتًا ويمكنه نطق النداء، ويمكن اختياريًا أن يسجّل Contador النداء في SQLite.

---

## بنية المستودع

```text
fila/
├── database/              # SQLite schema of the core
├── docs/                  # user manual (installation and operation)
├── lang/                  # application translation files (<code>.lang)
├── shared/                # protocol, queue service, types, SQLite repository
├── tests/                 # automated tests of the core
├── web-admin/             # PHP administration, indicators and actions
├── Contador/              # console utility that records calls in SQLite
│   └── README.md
├── Fila/                  # main ticket issuing and queue control app
│   └── README.md
├── Guiche/                # application used by the attendant
│   └── README.md
├── Painel/Painel_Laz/     # legacy Android/LAMW panel module
├── PainelDesk/            # TCP desktop panel
│   └── README.md
├── PainelAndroid/         # panel for Android TV / TV Box
│   └── README.md
├── bin/                   # binaries and distribution files
├── drivers/               # drivers and external dependencies
├── img/                   # images used in the documentation
├── tools/SQLiteStudio/    # SQLite helper tool
├── README.MD              # main documentation (Portuguese)
├── README_XX.md           # main documentation in other languages
└── readme.txt             # old Android/LAMW build instructions
```

---

## التقنيات المستخدمة

- Lazarus / Free Pascal؛
- LCL؛
- lNet / `lnetvisual`؛
- Indy / `indylaz`؛
- Synapse / `laz_synapse`؛
- UniqueInstance؛
- RxLib / `rxnew`؛
- LazSerialPort؛
- DataPortLasarus؛
- Fortes Report for Lazarus؛
- ZeosDB في وحدة Contador؛
- SQLDB / SQLite3Conn في نواة Fila؛
- SQLite في وحدة Contador؛
- LAMW في جزء من مشروع Android؛
- Inno Setup لحزم Windows.

---

## المتطلبات العامة للتطوير

- تثبيت Lazarus؛
- إصدار متوافق من Free Pascal؛
- حزم Lazarus التي يتطلبها كل مشروع؛
- تعريفات الطابعة الحرارية عند استخدامها؛
- ملف `sqlite3.dll` متوافق مع معمارية البرنامج على Windows، لسجل SQLite الجديد في Fila ولـ Contador؛
- أذونات جدار الحماية للمنافذ `8095` و`8096` و`8196`؛
- صلاحية الوصول إلى المنفذ التسلسلي عند استخدام طابعة تسلسلية؛
- بيئة LAMW مُعدّة عند العمل على إصدار Android.

---

## الترجمة السريعة (Build)

### Fila

افتح في Lazarus:

```text
Fila/Fila.lpi
```

قم بترجمة المشروع وتشغيل تطبيق `Fila`.

### Guichê

افتح في Lazarus:

```text
Guiche/Guiche.lpi
```

قم بترجمة المشروع وتشغيل تطبيق `Guiche`.

### PainelDesk

افتح مشروع شاشة سطح المكتب في المجلد:

```text
PainelDesk/
```

قم بترجمة الشاشة وتشغيلها.

### Contador

افتح في Lazarus:

```text
Contador/src/contador.lpi
```

قم بترجمة البرنامج الذي يعمل من سطر الأوامر.

---

## الإعداد الأساسي للنشر

مثال على شبكة محلية:

```text
Computer 1 - Fila server
IP: 192.168.0.10
Ports: 8095, 8096
Thermal printer attached

Computer 2 - Guichê 1
Fila IP: 192.168.0.10
Desk number: 1
Panel 1: 192.168.0.20

Computer 3 - PainelDesk
IP: 192.168.0.20
Port: 8196
```

ترتيب التشغيل الموصى به:

1. تشغيل **Fila**؛
2. إعداد **PainelDesk** وتشغيله؛
3. إعداد **Guichê** وتشغيله؛
4. اختبار إصدار رقم؛
5. اختبار النداء من الشباك؛
6. التحقق من العرض على الشاشة.

---

## دورة الخدمة

دورة حالات الرقم:

```text
AGUARDANDO (waiting)
   ↓ call
CHAMADA (called)
   ├─→ AUSENTE (absent)
   ├─→ CANCELADA (cancelled)
   ↓ start
EM_ATENDIMENTO (in service)
   ├─→ AUSENTE (absent)
   ├─→ CANCELADA (cancelled)
   ↓ finish
FINALIZADA (finished)
```

أي: في الانتظار ← تم النداء ← قيد الخدمة ← مكتملة، مع إمكانية الانتقال إلى «غائب» أو «ملغاة» من حالتي «تم النداء» و«قيد الخدمة».

يحافظ البروتوكول على التوافق مع الرسائل القديمة ويضيف أوامر اختيارية:

```text
ATENDIMENTO:INICIAR>A015>3>;
ATENDIMENTO:FINALIZAR>A015>3>;
ATENDIMENTO:AUSENTE>A015>3>;
ATENDIMENTO:CANCELAR>A015>3>reason;
```

يردّ الخادم بـ `ATENDIMENTO:OK>...` أو `ATENDIMENTO:ERRO>...`.

---

## الإدارة عبر الويب

يحتوي المجلد `web-admin/` على لوحة PHP. تقرأ المؤشرات والسجل من `fila.db`، لكنها ترسل تغييرات الحالة إلى خادم Fila عبر المنفذ `8095`، لتجنب أي اختلاف بين SQLite والطابور المحفوظ في الذاكرة.

يعتمد الإعداد على المتغيرات `FILA_DB_PATH` و`FILA_ADMIN_TOKEN` و`FILA_HOST` و`FILA_PORT`.

---

## بروتوكولات الرسائل

يستخدم النظام رسائل نصية بسيطة.

أمثلة من الشيفرة المصدرية:

```text
Fila:<type>><desk>;
Fila:<ticket>
FILA:<ticket>><desk>;
GUICHE><desk>:<ticket>;
GRUPO><group>:<description>;
```

تُتبادل هذه الرسائل بين Fila وGuichê وPainelDesk.

---

## ملاحظات مهمة

- يجب أن تكون Fila قيد التشغيل قبل أن يطلب Guichê الأرقام.
- يجب أن يستمع PainelDesk على المنفذ `8196` لاستقبال النداءات.
- قد يحجب جدار الحماية اتصالات TCP.
- تُحفظ الإعدادات في ملفات محلية.
- تعتمد وحدة Contador على SQLite وZeos و`sqlite3.dll` على Windows.
- توجد أجزاء قديمة في المشروع، خاصة ما يتعلق بـ Android/LAMW.
- تطورت بنية المشروع مع الوقت، لذا ما زالت بعض الأسماء والمجلدات تعكس قرارات سابقة.

---

## حالة المشروع

المشروع يعمل وله سجل استخدام فعلي.

الجهة المذكورة في التوثيق الأصلي:

- Secretaria da Saúde de Ribeirão Preto (أمانة الصحة في ريبيراو بريتو)

---

## تحسينات مقترحة

للتطوير المستقبلي:

- توثيق بروتوكول الاتصال في ملف مستقل؛
- إصدار نسخ مرقّمة ببرامج تنفيذية منفصلة؛
- مراجعة أسماء المجلدات وتوحيد حالة الأحرف؛
- إضافة ترخيص صريح إلى المستودع؛
- مراجعة وحدات Android/LAMW القديمة؛
- إنشاء برنامج تثبيت محدَّث لـ Windows؛
- فصل توثيق المستخدم والتثبيت والمطوّر؛
- إضافة لقطات شاشة محدَّثة لجميع الوحدات؛
- إضافة اختبارات لاتصالات TCP؛
- التحقق من توافق Windows/Linux لكل وحدة.

---

## المؤلف

تطوير **Marcelo Maurin Martins**.

GitHub: https://github.com/marcelomaurin

الموقع: http://maurinsoft.com.br/

---

## التكامل المستمر (CI) لـ Guichê

إلى جانب اختبارات النواة، يحتوي المستودع على سير العمل **Guiche full Lazarus build** الذي يترجم عميل Guichê بالكامل على Linux/GTK2 وينشر البرنامج التنفيذي كأثر باسم `Guiche-linux-x86_64`.

أصبح Guichê يعتمد في الاتصال على LCL + lNet فقط، وأُزيلت من هذه الوحدة الاعتماديات القديمة غير المستخدمة على Indy وDataPort.
