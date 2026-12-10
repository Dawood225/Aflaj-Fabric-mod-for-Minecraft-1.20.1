# أفلاج | Aflaj 1.1.0

مود ريّ مستقل مستوحى من الأفلاج العُمانية. شغّله على Minecraft Java 1.20.1 مع Fabric Loader وFabric API. جرّب على Fabric Loader 0.15.11 وFabric API 0.92.2+1.20.1 وJava 17. ضع ملف aflaj-1.1.0.jar مع Fabric API في مجلد mods لكل لاعب وللخادم.

للتحديث، استبدل ملف أفلاج السابق بملف الإصدار 1.1.0.

## أفلاج القرى

قد تجد في بعض القرى الصحراوية مأخذ ماء تحت مظلة حجرية وبجواره حقلا قمح وجزر. عند مدخل المزرعة يمتد ممر بين الحقلين. اتبع الساقية حتى التفرّع لتجد بوابة لكل جهة. تبدأ بوابة القمح مفتوحة وبوابة الجزر مغلقة. جرّب إغلاق الأولى وفتح الثانية لتشاهد الماء يغيّر مساره.

يختار مولّد القرى هذه المزرعة من بين مباني القرية الصحراوية المعتادة. إذا حدّثت عالمًا قديمًا، ابحث عن القرى في مناطق جديدة مع تفعيل توليد المنشآت.

في عالم Java 1.20.1 بالإعدادات العادية وبذرة `1804`، تقع أمّ فلج إحدى القرى عند `X 6805, Y 72, Z 847`.

## أول فلج

1. ضع بلوك **أمّ الفلج** (Falaj Springhead) فوق مصدر ماء ساكن مباشرة. يظهر الماء تحت فوهة النبع بعد نحو ثانية. يمكنك وضع دلو ماء في حفرة ثم تغطيتها بأمّ الفلج.
2. احفر صفًا بعمق بلوك واحد وضع فيه **سواقي الفلج** (Falaj Channel). اجعل السواقي وأمّ الفلج والتربة المحروثة على المستوى نفسه. تتصل السواقي من الجوانب الأربعة وتشكّل زوايا وتفرعات تلقائيًا.
3. اجعل لكل حقل فرعًا. عند وضع **بوابة الفلج** (Sluice Gate)، انظر على امتداد مجرى ذلك الفرع. يمر الماء بين فتحتي البوابة المتقابلتين. استخدم ساقية عادية عند التفرّع ثم ضع البوابة بعده.
4. انقر البوابة بالزر الأيمن للفتح والإغلاق. ويمكنك وضع ذراع على بلوك صلب ملاصق لها. تفتح البوابة عند وصول إشارة ريدستون وتغلق عند انقطاعها. تستجيب البوابة للتحكم اليدوي عند غياب الإشارة.
5. ازرع على بُعد خطوتين أفقيتين من ساقية مبتلّة. يُحسب البُعد بخطوات شمال وجنوب وشرق وغرب، فالبلوك القطري المجاور على بُعد خطوتين. تحصل التربة على رطوبة ماينكرافت المعتادة، وتسري عليها قواعد نمو المحاصيل العادية.

## توزيع الماء

كل أمّ فلج تغذّي أقرب **24 قطعة** متصلة بها. تحتسب البوابات المفتوحة ضمنها. يشترك الفرعان في هذه الحصة. جرّب بناء فرعين بطول 16 قطعة لكل فرع ثم افتح بوابتيهما. عندما تغلق أحدهما، يصل الماء إلى نهاية الفرع الآخر خلال نحو ثانية. قد تستغرق القناة المقطوعة أربع ثوانٍ لتجف. تحتفظ التربة برطوبتها فترة أطول وتجف حسب قواعد اللعبة. إذا وجدتَ ماءً عاديًا بجانب الحقل أو نزل المطر، يستمر أثرهما أيضًا.

## التصنيع

| الناتج | المكونات | ترتيب الصفوف من الأعلى |
|---|---|---|
| 8 سواقٍ | 3 حجر رملي | حجر، فراغ، حجر / فراغ، حجر، فراغ |
| أمّ الفلج | 5 حجر رملي، سبيكة نحاس، دلو ماء | فراغ، نحاس، فراغ / حجر، دلو، حجر / حجر، حجر، حجر |
| بوابة | سبيكة نحاس، عصوان، لوح خشب، ساقية | فراغ، نحاس، فراغ / عصا، خشب، عصا / فراغ، ساقية، فراغ |

تظهر الوصفات في كتاب التصنيع عند الحصول على الحجر الرملي، ودلو الماء، ثم الساقية. يعود الدلو الفارغ عند تصنيع أمّ الفلج. في الوضع الإبداعي تجد القطع في تبويب البلوكات الوظيفية.

## Build and tests

Build with Java 17 using `./gradlew clean build remapModTestJar` or `gradlew.bat clean build remapModTestJar`. The player JAR is in build/libs. The test companion is for temporary test instances. Run Fabric GameTest with Fabric API, the Fabric GameTest API module for 1.20.1, the mod and its test companion. Set `-Dfabric-api.gametest` and optionally `-Dfabric-api.gametest.report-file=results.xml`. To validate baked models, start a test client with the companion and `-Daflaj.check=true`. Optional resource regeneration uses Python 3 and Pillow with `python tools/generate_resources.py`.

Use `python tools/check_meshes.py` to check the assembled multipart states and inventory models for overlapping faces and UV coordinates outside the sprite.

Run `python tools/generate_garden.py` to regenerate the shipped village template. To exercise village generation, launch a fresh creative or spectator test world with structures enabled, the test companion and `-Daflaj.checkVillages=true`. To reproduce the normal-overworld check, use seed 1804 and add `-Daflaj.searchX=6848 -Daflaj.searchZ=848`. The check locates actual village starts, inspects the crops and channels, and operates both gates. It logs `AFLAJ_VILLAGE_PASS` on success.
