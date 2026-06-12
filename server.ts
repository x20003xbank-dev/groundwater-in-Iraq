import express from 'express';
import path from 'path';
import { fileURLToPath } from 'url';
import { GoogleGenAI } from "@google/genai";

const localFilename = (typeof import.meta !== 'undefined' && import.meta.url)
  ? fileURLToPath(import.meta.url)
  : __filename;

const localDirname = (typeof import.meta !== 'undefined' && import.meta.url)
  ? path.dirname(localFilename)
  : __dirname;

const app = express();
const port = process.env.PORT || 3000;

app.use(express.json());

// Lazy-loaded Gemini Client
let aiClient: GoogleGenAI | null = null;

function getGeminiClient(): GoogleGenAI {
  if (!aiClient) {
    const apiKey = process.env.GEMINI_API_KEY;
    if (!apiKey) {
      throw new Error("GEMINI_API_KEY_MISSING");
    }
    aiClient = new GoogleGenAI({
      apiKey: apiKey,
      httpOptions: {
        headers: {
          'User-Agent': 'aistudio-build',
        }
      }
    });
  }
  return aiClient;
}

// 1. AI Analysis EndPoint for specific Governorate
app.post('/api/analyze', async (req, res) => {
  const { governorate, system } = req.body;
  if (!governorate) {
    return res.status(400).json({ error: 'No governorate provided' });
  }

  try {
    const ai = getGeminiClient();
    const prompt = `
      أنت خبير هيدرولوجي عراقي ومستشار في المياه الجوفية لمرصد "رافد".
      قم بتقديم تحليل تفصيلي وعلمي وبأدق المصطلحات المائية لمحافظة "${governorate.nameAr}" (${governorate.nameEn}) بناءً على المؤشرات التالية:
      - الخزان الجوفي الرئيسي: ${governorate.aquiferNameAr} (${governorate.aquiferNameEn})
      - التكوين الجيولوجي: ${governorate.formationAr} (${governorate.formationEn})
      - عمق المياه الجوفية: من ${governorate.averageDepthMin} إلى ${governorate.averageDepthMax} متر
      - ملوحة المياه (TDS): ${governorate.averageTds} جزء بالمليون (ppm)
      - رطوبة التربة السطحية: ${governorate.surfaceSoilMoisture}%
      - شذوذ الجاذبية (GRACE-FO): ${governorate.gravityAnomalyMgall} مليغال
      - تصنيف المياه الجوفية: ${governorate.isFossilWater ? "مياه أحفورية قديمة غير متجددة" : "مياه متجددة"}
      
      المطلوب توليد تقرير استشاري باللغة العربية يتضمن:
      1. الوضع العام للخزان المائي في المحافظة من حيث التدفق والاستدامة.
      2. تحليل الملوحة وعلاقتها بمستويات الصلاحية للزراعة والشرب.
      3. نصيحة حفر الآبار في هذه المحافظة (مجدٍ علمياً؟ الأعماق المطلوبة؟ المحاذير؟)
      4. إرشادات للحكومة والمزارعين لتقنيات الري والترشيد المناسبة. Include bullet points.
    `;

    const response = await ai.models.generateContent({
      model: "gemini-3.5-flash",
      contents: prompt,
      config: {
        systemInstruction: "أنت المستشار الهيدرولوجي لمرصد رافد العراقي للمياه الجوفية. أجب بأسلوب علمي رصين ومقنع باللغة العربية وبمظهر منسق.",
      }
    });

    return res.json({ analysis: response.text });
  } catch (error: any) {
    console.error("Gemini Error:", error);
    if (error.message === "GEMINI_API_KEY_MISSING") {
      return res.json({
        analysis: `⚙️ **تنبيه مفتاح API الذكاء الاصطناعي مفقود!**\n\nنود إعلامك بأن تحليل الذكاء الاصطناعي المباشر لمرصد رافد يتطلب إعداد مفتاح \`GEMINI_API_KEY\` في الإعدادات.\n\n### 💧 تحليل محاكاة علمي للمحافظة:\n- **محافظة**: ${governorate.nameAr}\n- **التقييم**: المياه الجوفية تحت تصنيفات الخزان (${governorate.aquiferNameAr}) تقع على عمق متوسط ${((governorate.averageDepthMin + governorate.averageDepthMax) / 2).toFixed(1)} متر.\n- **الجودة**: الملوحة الحالية المقدرة بـ ${governorate.averageTds} ppm تُعتبر ${governorate.averageTds < 1000 ? "عذبة وصالحة للشرب والزراعة الكثيفة" : governorate.averageTds < 3000 ? "متوسطة الملوحة وصالحة للمحاصيل المقاومة والنخيل" : "مالحة جداً وتتطلب تحلية متطورة وتجنب الري المباشر للتربة لتفادي الملوحة"}.\n- **مستوى شحن مروحة الخزان**: ${governorate.rechargeRateAr}.`
      });
    }
    return res.status(500).json({ error: 'Failed to process AI request' });
  }
});

// 2. Chatbot Consultation EndPoint (Rafid Hydrologist AI)
app.post('/api/chat', async (req, res) => {
  const { message, history } = req.body;
  if (!message) {
    return res.status(400).json({ error: 'No message provided' });
  }

  try {
    const ai = getGeminiClient();
    
    // Map custom history with general structures if provided, otherwise simple messaging
    const promptContext = `
      المستخدم يسأل: "${message}"
      تحدث بمقام خبير مياه جوفية عراقي ومستشار في مرصد "رافد". أجب بأسلوب علمي مقتضب وجميل ومبسط باللغة العربية.
    `;

    const response = await ai.models.generateContent({
      model: "gemini-3.5-flash",
      contents: promptContext,
      config: {
        systemInstruction: "أنت 'رافد الذكي'، المساعد الافتراضي وخبير شؤون المياه الجوفية والآبار في العراق. تقدم إجابات هيدرولوجية موثوقة ومبنية على أسس الاستدامة.",
      }
    });

    return res.json({ reply: response.text });
  } catch (error: any) {
    console.error("Gemini Chat Error:", error);
    if (error.message === "GEMINI_API_KEY_MISSING") {
      // Simulate answer beautifully
      let botResponse = `أهلاً بك في مرصد رافد للمياه الجوفية العراقية. (ملاحظة: مفتاح API الذكاء الاصطناعي غير متصل حالياً، لذا أقدم لك إجابة ذكية محاكاة).\n\nبصفتي خبيراً هيدرولوجياً مائياً، تفضل بطرح أسئلتك حول الخزانات المائية العراقية (خزان الدمام الجيري، السهل الرسوبي، البختياري، أو خزان الدبدبة). بشكل عام، تعاني الموارد المائية في العراق من شح موسم الأمطار وتطلب مكافحة التملح بالتنقيط ووقف الهدر لمنع تصحر بادية الموصل والأنبار وبحيرات النجف والسماوة.`;
      
      const msgLower = message.toLowerCase();
      if (msgLower.includes("مطر") || msgLower.includes("شحن") || msgLower.includes("امطار")) {
        botResponse = `بخصوص شحن الخزانات الجوفية عبر مياه الأمطار وسيول الوديان:\n\nفي العراق تلعب سدود حمرين والوند والتلال الشرقية دوراً كبيراً في ديالى وواسط، بينما تتغذى الأراضي الكوردستانية من ذوبان الثلوج مباشرة بمعدلات مرتفعة جداً (تصل لأقصاها في دهوك وأربيل والسليمانية). أما في الهضبة الغربية للأنبار فمعدل الشحن السنوي شبه معدوم وتعتبر مياه ديمومة أحفورية غير متجددة.`;
      } else if (msgLower.includes("بئر") || msgLower.includes("حفر") || msgLower.includes("ابار")) {
        botResponse = `حول حفر الآبار وشروطها:\n1. **الترخيص الرسمي**: يجب الحصول على ترخيص حفر لضمان عدم السحب العشوائي الجائر من الخزان المائي.\n2. **تحديد الأعماق**: يختلف العمق اللازم بشكل شاسع؛ فبينما يبلغ في بغداد وبابل والجنوب حوالي 10-30 متر، يمتد في المثنى وبادية السماوة والأنبار من 100 إلى أكثر من 250 متر.\n3. **فحص الملوحة (TDS)**: ينبغي فحص تركيز الملوحة لتحديد جودة المياه والزراعة المناسبة لها.`;
      } else if (msgLower.includes("ملوح") || msgLower.includes("ملح") || msgLower.includes("tds")) {
        botResponse = `الملوحة الكلية للمواد الصلبة الذائبة (TDS) هي المقياس الأساسي لجودة المياه الناتجة عن الآبار:\n- **أقل من 600 ppm**: عذبة مثالية للزراعة المباشرة والاستخدام المنزلي (كما في دهوك وسليمانية وأربيل).\n- **من 600 إلى 1500 ppm**: ملوحة مقبولة، صالحة لأكثر المحاصيل الحقلية.\n- **من 1500 إلى 3000 ppm**: ملوحة متوسطة (أغلب السهل الرسوبي والنجف)، صالحة للمحاصيل المقاومة كالشعير والذرة وسقاية النخيل بالتنقيط.\n- **أعلى من 3000 ppm**: مالحة كبريتية جداً (البصرة، المثنى، ميسان)، تتطلب تصفية أو تحلية بالضغط الإسموزي العكسي لمنع تصحر التربة.`;
      }
      return res.json({ reply: botResponse });
    }
    return res.status(500).json({ error: 'Failed to process chat request' });
  }
});

async function initServer() {
  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    // Serve frontend static assets in production
    app.use(express.static(path.join(localDirname, 'dist')));

    // Wildcard routing to handle React Router client side paths correctly
    app.get('*', (req, res) => {
      res.sendFile(path.join(localDirname, 'dist', 'index.html'));
    });
  }

  app.listen(port, () => {
    console.log(`Rafid Hydrological Server running on http://localhost:${port}`);
  });
}

initServer();
