import { useState, useEffect, useRef } from 'react';
import { 
  Droplets, 
  Activity, 
  Search, 
  Database, 
  AlertTriangle, 
  Thermometer, 
  Gauge, 
  Send, 
  Layers, 
  RefreshCw, 
  Sliders, 
  Wifi, 
  Check, 
  Bot, 
  User, 
  Info, 
  HelpCircle,
  TrendingDown,
  TrendingUp,
  Globe
} from 'lucide-react';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid, Cell } from 'recharts';
import { iraqGovernoratesData, GovernorateHydroInfo } from './data/groundwater';

export default function App() {
  // State variables
  const [selectedGov, setSelectedGov] = useState<GovernorateHydroInfo>(iraqGovernoratesData[0]);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedRegion, setSelectedRegion] = useState<string>('all');
  const [customDepth, setCustomDepth] = useState(50);
  const [customTds, setCustomTds] = useState(1500);
  
  // Gemini AI Report States
  const [aiReport, setAiReport] = useState<string>('');
  const [isGeneratingReport, setIsGeneratingReport] = useState(false);
  
  // Chat Companion States
  const [chatMessages, setChatMessages] = useState<Array<{ sender: 'user' | 'bot'; text: string }>>([
    { sender: 'bot', text: 'مرحباً بيك في رافد الذكي! أنا مستشارك المائي المتكامل لمرصد المياه الجوفية العراقية. اسألني عن جودة المياه، حفر الآبار، أو طرق الري الملائمة لأي محافظة.' }
  ]);
  const [chatInput, setChatInput] = useState('');
  const [isChatLoading, setIsChatLoading] = useState(false);
  
  // Telemetry Clock & Simulation Values
  const [telemetryTime, setTelemetryTime] = useState<string>('');
  const [satelliteSignal, setSatelliteSignal] = useState<'connected' | 'searching' | 'weak'>('connected');
  const [scanProgress, setScanProgress] = useState(94.2);
  const chatEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    // Sync time to show real time beautifully
    const updateTime = () => {
      const now = new Date();
      setTelemetryTime(now.toLocaleString('ar-IQ', { timeZone: 'UTC', hour12: false }) + ' UTC');
    };
    updateTime();
    const interval = setInterval(updateTime, 1000);
    return () => clearInterval(interval);
  }, []);

  useEffect(() => {
    // Keep chat scrolled down
    chatEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [chatMessages]);

  // Regional filtering map
  const regions = [
    { id: 'all', nameAr: 'كل المحافظات' },
    { id: 'north', nameAr: 'المنطقة الشمالية والجبلية' },
    { id: 'central', nameAr: 'السهل الرسوبي والوسط' },
    { id: 'south', nameAr: 'الفرات الأوسط والجنوب والأهوار' },
    { id: 'desert', nameAr: 'الهضبة الغربية والبادية' }
  ];

  // Map individual governorates to regions
  const getRegionOfGov = (id: number): string => {
    if ([3, 8, 9, 10, 14].includes(id)) return 'north';     // Erbil, Nineveh, Sulaymaniyah, Dahuk, Kirkuk
    if ([1, 12, 13].includes(id)) return 'central';        // Baghdad, Saladin, Diyala
    if ([2, 5].includes(id)) return 'desert';              // Anbar, Muthanna
    return 'south';                                        // Basra, Najaf, Karbala, Dhi Qar, Babil, Wasit, Qadisiyah, Maysan
  };

  // Filter list
  const filteredGovernorates = iraqGovernoratesData.filter(gov => {
    const matchesSearch = gov.nameAr.includes(searchQuery) || gov.nameEn.toLowerCase().includes(searchQuery.toLowerCase());
    const govRegion = getRegionOfGov(gov.id);
    const matchesRegion = selectedRegion === 'all' || govRegion === selectedRegion;
    return matchesSearch && matchesRegion;
  });

  // Call API for Gemini Hydrologist Analysis deep-dive
  const generateAiReport = async (gov: GovernorateHydroInfo) => {
    setIsGeneratingReport(true);
    setAiReport('');
    try {
      const response = await fetch('/api/analyze', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({ governorate: gov })
      });
      const data = await response.json();
      if (data.analysis) {
        setAiReport(data.analysis);
      } else {
        setAiReport('عذراً، لم نتمكن من تحليل المستند حالياً. يرجى المحاولة لاحقاً.');
      }
    } catch (error) {
      console.error(error);
      setAiReport('حدث خطأ في الاتصال بالمرصد الافتراضي. تأكد من عمل خادم رافد بشكل صحيح.');
    } finally {
      setIsGeneratingReport(false);
    }
  };

  // Chat message submission
  const handleSendMessage = async (e?: React.FormEvent, customMsg?: string) => {
    if (e) e.preventDefault();
    const textToSend = customMsg || chatInput;
    if (!textToSend.trim()) return;

    // Add user message
    setChatMessages(prev => [...prev, { sender: 'user', text: textToSend }]);
    if (!customMsg) setChatInput('');
    setIsChatLoading(true);

    try {
      const response = await fetch('/api/chat', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({ message: textToSend })
      });
      const data = await response.json();
      if (data.reply) {
        setChatMessages(prev => [...prev, { sender: 'bot', text: data.reply }]);
      } else {
        setChatMessages(prev => [...prev, { sender: 'bot', text: 'لم أستطع الحصول على رد علمي، يرجى المحاولة مرة ثانية.' }]);
      }
    } catch (e) {
      console.error(e);
      setChatMessages(prev => [...prev, { sender: 'bot', text: 'حدث خطأ في الاتصال بالخادم الذكي. تأكد من تشغيل الخادم بشكل صحيح.' }]);
    } finally {
      setIsChatLoading(false);
    }
  };

  // Predefined quick consultation questions
  const quickQuestions = [
    { label: "شحن مياه الأمطار في العراق", query: "كيف يتم شحن المياه الجوفية سنوياً بالأمطار؟" },
    { label: "محاذير تملح الآبار", query: "ماذا تعني ملوحة آبار المياه (TDS) وكيف تتأثر التربة بالري؟" },
    { label: "المياه الأحفورية غير المتجددة", query: "ما هي مخاطر استهلاك طبقة المياه الأحفورية في بادية الأنبار والسماوة؟" }
  ];

  // TDS Rating calculator
  const getTdsRating = (tdsValue: number) => {
    if (tdsValue < 500) return { label: 'عذبة ممتازة', color: 'text-emerald-400', bg: 'bg-emerald-500/10', border: 'border-emerald-500/20' };
    if (tdsValue < 1000) return { label: 'عذبة مقبولة', color: 'text-teal-400', bg: 'bg-teal-500/10', border: 'border-teal-500/20' };
    if (tdsValue < 2000) return { label: 'متوسطة الملوحة (بستنية)', color: 'text-indigo-400', bg: 'bg-indigo-500/10', border: 'border-indigo-500/20' };
    if (tdsValue < 3000) return { label: 'مالحة (مقاومة للرعي)', color: 'text-amber-400', bg: 'bg-amber-500/10', border: 'border-amber-500/20' };
    return { label: 'شديدة الملوحة (خطرة صخرية)', color: 'text-rose-400', bg: 'bg-rose-500/10', border: 'border-rose-500/20' };
  };

  // Soil moisture color rating 
  const getMoistureRating = (val: number) => {
    if (val < 20) return { text: 'جافة جداً', css: 'bg-amber-500' };
    if (val < 35) return { text: 'شبه جافة', css: 'bg-emerald-600' };
    return { text: 'رطبة كافية', css: 'bg-aquatic-500' };
  };

  // Drilling feasibility dynamic output
  const checkDrillingFeasibility = (depth: number, tds: number) => {
    let score = 100;
    const reasons: string[] = [];

    if (depth > 200) {
      score -= 30;
      reasons.push("تكاليف الحفر مرتفعة جداً وتطلب طاقة مضخات استثنائية.");
    } else if (depth > 120) {
      score -= 15;
      reasons.push("أعماق حفر كبيرة تتطلب رخصة استثنائية من وزارة الموارد المائية.");
    }

    if (tds > 3000) {
      score -= 40;
      reasons.push("الملوحة العالية جداً تمنع استخدام هذه البئر للري المباشر دون تحلية.");
    } else if (tds > 1500) {
      score -= 15;
      reasons.push("ملوحة متوسطة؛ الآبار صالحة فقط للنخيل ومحاصيل مقاومة وتتطلب ري بالتنقيط.");
    }

    if (selectedGov.isFossilWater) {
      score -= 20;
      reasons.push("المحافظة الحالية تقع فوق خزان أحفوري غير متجدد، الحفر العشوائي يستنزف الاحتياطي الوطني التاريخي.");
    }

    let scale = "مجدٍ جداً وآمن";
    let color = "text-emerald-400";
    if (score < 50) {
      scale = "غير مجدٍ هيدرولوجياً وصعب الاستدامة";
      color = "text-rose-400";
    } else if (score < 80) {
      scale = "مجدٍ بشروط رعاية مائية صارمة";
      color = "text-amber-400";
    }

    return { score, scale, color, reasons };
  };

  const feasibilityResult = checkDrillingFeasibility(customDepth, customTds);

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 selection:bg-teal-500 selection:text-slate-950 flex flex-col font-sans" id="rafid-app">
      
      {/* 1. Header & Live Telemetry Banner */}
      <header className="border-b border-slate-800/60 bg-slate-900/60 backdrop-blur-md sticky top-0 z-50 px-4 py-3" id="main-header">
        <div className="max-w-7xl mx-auto flex flex-col md:flex-row justify-between items-center gap-4">
          
          {/* Logo & Slogan */}
          <div className="flex items-center gap-3">
            <div className="h-10 w-10 bg-teal-500/15 border border-teal-500/30 rounded-lg flex items-center justify-center text-teal-400 shadow-[0_0_15px_rgba(20,184,166,0.15)] animate-pulse-slow">
              <Droplets className="h-6 w-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-xl font-bold tracking-wide text-slate-100">رَافِــد</h1>
                <span className="text-xs bg-teal-500/20 text-teal-300 px-1.5 py-0.5 rounded font-mono">v1.2 Web</span>
              </div>
              <p className="text-xs text-slate-400 font-medium">المرصد الرقمي الموحد لبيانات واستكشاف المياه الجوفية في العراق</p>
            </div>
          </div>

          {/* Real-time Telemetry Stats block */}
          <div className="flex flex-wrap items-center gap-4 bg-slate-950/80 border border-slate-800/80 px-4 py-2 rounded-lg text-xs">
            <div className="flex items-center gap-2">
              <span className="w-2 h-2 rounded-full bg-emerald-500 animate-ping"></span>
              <span className="text-slate-400">القمر GRACE-FO:</span>
              <span className="font-mono text-teal-400 font-semibold flex items-center gap-1">
                <Wifi className="h-3.5 w-3.5" /> متصل بـ 96%
              </span>
            </div>
            
            <div className="hidden sm:block w-[1px] h-4 bg-slate-800"></div>

            <div className="hidden sm:flex items-center gap-2">
              <span className="text-slate-400">الماسح الميكروي للتربة:</span>
              <span className="font-mono text-emerald-400 font-semibold">{scanProgress}%</span>
            </div>

            <div className="hidden md:block w-[1px] h-4 bg-slate-800"></div>

            <div className="flex items-center gap-2">
              <span className="text-slate-400 font-mono">توقيت المرصد:</span>
              <span className="font-mono text-slate-300 tabular-nums">{telemetryTime || 'جاري المزامنة...'}</span>
            </div>
          </div>

        </div>
      </header>

      {/* Hero Intro banner */}
      <section className="bg-gradient-to-b from-teal-950/20 via-slate-950 to-slate-950 pt-8 pb-4 px-4 text-center border-b border-slate-900" id="hero-intro">
        <div className="max-w-4xl mx-auto">
          <h2 className="text-3xl font-extrabold text-transparent bg-clip-text bg-gradient-to-r from-teal-200 via-aquatic-100 to-teal-100 md:text-4xl">
            مُسْتَكْشِف الخَزّانَات الجَوْفِيَّة العِرَاقِيّة
          </h2>
          <p className="text-sm text-slate-400 mt-2 max-w-2xl mx-auto leading-relaxed">
            المنصة الجيوهيدرولوجية العراقية الشاملة لرصد أحواض دجلة والفرات، تقدير جودة السائل المائي الكلي (TDS)، وحساب محاذاة طاقة شحن المياه الجوفية بالاعتماد على التحليلات المستدامة والذكاء الاصطناعي.
          </p>
        </div>
      </section>

      {/* Main Full-Stack Application Grid */}
      <main className="flex-1 max-w-7xl mx-auto w-full p-4 grid grid-cols-1 lg:grid-cols-12 gap-6" id="app-main-grid">

        {/* FRONT-LEFT: interactive sidebar filters and Iraqi Governorates Grid selector (Col span: 5) */}
        <section className="lg:col-span-5 flex flex-col gap-6" id="left-column">
          
          <div className="bg-slate-900/40 border border-slate-800/80 rounded-xl p-4 backdrop-blur-sm relative overflow-hidden shadow-lg">
            
            {/* Ambient scanner line mock for visual polish */}
            <div className="scanner-line"></div>

            <div className="flex items-center justify-between mb-4 relative z-10">
              <h3 className="font-bold flex items-center gap-2 text-teal-400 text-sm">
                <Globe className="h-4 w-4" /> خريطة الأحواض الإقليمية والمحافظات
              </h3>
              <span className="text-[11px] bg-slate-800 text-slate-300 font-mono px-2 py-0.5 rounded">
                العراق ({iraqGovernoratesData.length} محافظة)
              </span>
            </div>

            {/* Region Select Tabs */}
            <div className="flex flex-wrap gap-1.5 mb-4 relative z-10">
              {regions.map(r => (
                <button
                  key={r.id}
                  onClick={() => setSelectedRegion(r.id)}
                  className={`text-xs px-2.5 py-1.5 rounded-md border transition-all duration-250 ${
                    selectedRegion === r.id 
                      ? 'bg-teal-500/20 text-teal-300 border-teal-500/40 font-semibold' 
                      : 'bg-slate-950/40 border-slate-800/60 text-slate-400 hover:text-slate-300 hover:border-slate-800'
                  }`}
                >
                  {r.nameAr}
                </button>
              ))}
            </div>

            {/* Search Input */}
            <div className="relative mb-4 relative z-10">
              <span className="absolute inset-y-0 right-3 flex items-center text-slate-500">
                <Search className="h-3.5 w-3.5" />
              </span>
              <input
                type="text"
                placeholder="ابحث عن محافظة عراقية..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="w-full bg-slate-950/80 border border-slate-800 text-xs text-slate-200 rounded-lg py-2.5 pr-9 pl-3 focus:outline-none focus:border-teal-500/60 focus:ring-1 focus:ring-teal-500/20 transition-all placeholder:text-slate-600"
              />
            </div>

            <div className="text-[11px] text-slate-500 mb-2 font-medium">اضغط لتحديد المحافظة وعرض تقارير خزانها الجوي:</div>

            {/* Interactive Grid of Iraqi governorates */}
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2 max-h-[290px] overflow-y-auto pr-1 relative z-10">
              {filteredGovernorates.length > 0 ? (
                filteredGovernorates.map(gov => {
                  const isSelected = selectedGov.id === gov.id;
                  const tdsRating = getTdsRating(gov.averageTds);
                  return (
                    <button
                      key={gov.id}
                      onClick={() => {
                        setSelectedGov(gov);
                        setAiReport(''); // Clear previous report when changing
                      }}
                      className={`p-3 rounded-lg border text-right transition-all duration-200 relative overflow-hidden group ${
                        isSelected 
                          ? 'bg-gradient-to-br from-teal-950/40 to-slate-900 border-teal-500 shadow-[0_4px_12px_rgba(20,184,166,0.12)]' 
                          : 'bg-slate-950/50 border-slate-800/60 hover:border-slate-700/80 hover:bg-slate-900/30'
                      }`}
                    >
                      <div className="flex justify-between items-start">
                        <span className={`text-[10px] font-semibold tracking-wide uppercase px-1.5 py-0.5 rounded ${
                          gov.isFossilWater ? 'bg-amber-950/50 text-amber-400 border border-amber-900/30' : 'bg-teal-950/50 text-teal-400 border border-teal-900/20'
                        }`}>
                          {gov.isFossilWater ? 'أحفوري' : 'متجدد'}
                        </span>
                        <span className="text-[9px] text-slate-500 font-mono">ID: {gov.id}</span>
                      </div>
                      <h4 className={`text-sm font-bold mt-2 transition-colors ${isSelected ? 'text-teal-400' : 'text-slate-200 group-hover:text-slate-100'}`}>
                        {gov.nameAr}
                      </h4>
                      <p className="text-[10px] text-slate-500 mt-1 font-mono">{gov.nameEn}</p>
                      
                      {/* Depth indicator line at bottom of each card */}
                      <div className="mt-2 flex items-center justify-between text-[10px] text-slate-400 font-mono">
                        <span>TDS: {gov.averageTds}</span>
                        <span>عمق: {gov.averageDepthMin}m</span>
                      </div>
                    </button>
                  );
                })
              ) : (
                <div className="col-span-3 text-center py-8 text-xs text-slate-500">
                  لا توجد نتائج مطابقة لمؤشرات البحث الحالية.
                </div>
              )}
            </div>

          </div>

          {/* DRILLING CALCULATOR PANEL */}
          <div className="bg-slate-900/40 border border-slate-800/80 rounded-xl p-4 backdrop-blur-sm relative" id="drilling-calculator">
            <h3 className="font-bold border-b border-slate-800 pb-2 flex items-center gap-2 text-teal-400 text-sm">
              <Sliders className="h-4 w-4" /> حاسبة الجدوى ومحاكاة حفر الآبار في {selectedGov.nameAr}
            </h3>

            <div className="space-y-4 mt-4">
              {/* Depth Slider */}
              <div>
                <div className="flex justify-between text-xs mb-1">
                  <span className="text-slate-300">العمق المستهدف للحفر:</span>
                  <span className="font-mono text-teal-400 font-semibold">{customDepth} متر</span>
                </div>
                <input
                  type="range"
                  min="5"
                  max="350"
                  value={customDepth}
                  onChange={(e) => setCustomDepth(Number(e.target.value))}
                  className="w-full accent-teal-500 bg-slate-950 h-1.5 rounded-lg cursor-pointer"
                />
                <div className="flex justify-between text-[9px] text-slate-500 mt-1 font-mono">
                  <span>5m (ضحل)</span>
                  <span>100m (متوسط)</span>
                  <span>350m (عميق دقيق)</span>
                </div>
              </div>

              {/* TDS Input */}
              <div>
                <div className="flex justify-between text-xs mb-1">
                  <span className="text-slate-300">تركيز الأملاح الذائبة المتوقع (TDS):</span>
                  <span className="font-mono text-teal-400 font-semibold">{customTds} ppm</span>
                </div>
                <input
                  type="range"
                  min="200"
                  max="5000"
                  step="50"
                  value={customTds}
                  onChange={(e) => setCustomTds(Number(e.target.value))}
                  className="w-full accent-teal-500 bg-slate-950 h-1.5 rounded-lg cursor-pointer"
                />
                <div className="flex justify-between text-[9px] text-slate-500 mt-1 font-mono">
                  <span>200 ppm (عذب)</span>
                  <span>2000 ppm (مائل للملوحة)</span>
                  <span>5000 ppm (شديد الملوحة)</span>
                </div>
              </div>

              {/* Outputs Area */}
              <div className="bg-slate-950/60 border border-slate-800 p-3 rounded-lg text-xs space-y-2">
                <div className="flex justify-between items-center border-b border-slate-900 pb-1.5">
                  <span className="text-slate-400 font-medium">التقييم العلمي والتنظيمي:</span>
                  <span className={`font-bold ${feasibilityResult.color}`}>
                    {feasibilityResult.scale}
                  </span>
                </div>

                <div className="flex justify-between items-center">
                  <span className="text-slate-400 font-medium">نسبة الأمان والجدوى:</span>
                  <span className="font-mono font-bold text-teal-300">{feasibilityResult.score}%</span>
                </div>

                {feasibilityResult.reasons.length > 0 && (
                  <div className="pt-2 border-t border-slate-900">
                    <div className="text-[10px] text-amber-500 flex items-center gap-1 mb-1 font-bold">
                      <AlertTriangle className="h-3 w-3" /> تنبيهات هيدرولوجية:
                    </div>
                    <ul className="list-disc list-inside space-y-1 text-[10px] text-slate-400 leading-relaxed pr-1">
                      {feasibilityResult.reasons.map((r, idx) => (
                        <li key={idx}>{r}</li>
                      ))}
                    </ul>
                  </div>
                )}
              </div>
            </div>
          </div>

        </section>

        {/* FRONT-RIGHT: Selected Governorate Deep Metrics (Col span: 7) */}
        <section className="lg:col-span-7 flex flex-col gap-6" id="right-column-data">
          
          {/* PRIMARY INFO CARD OF SELECTED GOVERNORATE */}
          <div className="bg-slate-900/40 border border-slate-800/80 rounded-xl p-6 backdrop-blur-sm relative" id="selected-gov-board">
            
            {/* Corner Fossil Glow element */}
            <div className={`absolute top-0 left-0 w-24 h-24 bg-gradient-to-br rounded-tr-xl opacity-10 pointer-events-none transition-all ${
              selectedGov.isFossilWater ? 'from-amber-500' : 'from-teal-500'
            }`}></div>

            <div className="flex flex-col md:flex-row justify-between items-start md:items-center border-b border-slate-800/80 pb-4 mb-4 gap-4">
              <div>
                <div className="flex items-center gap-3">
                  <h2 className="text-2xl font-extrabold text-teal-400">{selectedGov.nameAr}</h2>
                  <span className="text-xs bg-slate-800 px-2 py-0.5 text-slate-300 rounded-md font-mono">{selectedGov.nameEn}</span>
                </div>
                <p className="text-xs text-slate-400 mt-1">تتبع طبقات: <span className="text-slate-200 font-medium">{selectedGov.aquiferNameAr}</span></p>
              </div>

              <div className="flex gap-2 text-xs">
                <span className={`px-2.5 py-1 rounded border ${
                  selectedGov.isFossilWater 
                    ? 'bg-amber-500/10 border-amber-500/20 text-amber-400 font-bold' 
                    : 'bg-teal-500/10 border-teal-500/20 text-teal-400 font-bold'
                }`}>
                  {selectedGov.isFossilWater ? 'مستودع مائي أحفوري غير متجدد' : 'خزان مائي متجدد'}
                </span>
              </div>
            </div>

            {/* Description Text */}
            <div className="text-slate-300 text-xs leading-relaxed space-y-3">
              <p>{selectedGov.descriptionAr}</p>
              <p className="text-slate-400 text-[11px] font-mono leading-relaxed" dir="ltr">{selectedGov.descriptionEn}</p>
            </div>

            {/* 6 Grid Metrics representation */}
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-4 mt-6">
              
              {/* Depth Index card */}
              <div className="bg-slate-950/60 p-3 rounded-xl border border-slate-800/50">
                <div className="text-[11px] text-slate-500 flex items-center gap-1.5 mb-1.5">
                  <span className="p-0.5 rounded bg-sky-500/10 text-sky-400"><Layers className="h-3 w-3" /></span>
                  عمق المياه المقدر
                </div>
                <div className="font-mono text-lg font-bold text-sky-400">
                  {selectedGov.averageDepthMin} - {selectedGov.averageDepthMax} <span className="text-xs text-slate-400">متر</span>
                </div>
                <span className="text-[9px] text-slate-500">مستوى السطح الترابي</span>
              </div>

              {/* TDS Chemical Metric */}
              <div className="bg-slate-950/60 p-3 rounded-xl border border-slate-800/50">
                <div className="text-[11px] text-slate-500 flex items-center gap-1.5 mb-1.5">
                  <span className="p-0.5 rounded bg-teal-500/10 text-teal-400"><Droplets className="h-3 w-3" /></span>
                  الملوحة الكلية (TDS)
                </div>
                <div className="font-mono text-lg font-bold text-teal-400">
                  {selectedGov.averageTds} <span className="text-xs text-slate-400">ppm</span>
                </div>
                <span className={`text-[9px] font-medium ${getTdsRating(selectedGov.averageTds).color}`}>
                  {getTdsRating(selectedGov.averageTds).label}
                </span>
              </div>

              {/* Safe Extraction rate */}
              <div className="bg-slate-950/60 p-3 rounded-xl border border-slate-800/50">
                <div className="text-[11px] text-slate-500 flex items-center gap-1.5 mb-1.5">
                  <span className="p-0.5 rounded bg-emerald-500/10 text-emerald-400"><Database className="h-3 w-3" /></span>
                  السحب السنوي الآمن
                </div>
                <div className="font-mono text-lg font-bold text-emerald-400">
                  {selectedGov.safeAnnualExtractionMcm} <span className="text-xs text-slate-400">MCM</span>
                </div>
                <span className="text-[9px] text-slate-500">مليون متر مكعب سنوي</span>
              </div>

              {/* Thermal level */}
              <div className="bg-slate-950/60 p-3 rounded-xl border border-slate-800/50">
                <div className="text-[11px] text-slate-500 flex items-center gap-1.5 mb-1.5">
                  <span className="p-0.5 rounded bg-rose-500/10 text-rose-400"><Thermometer className="h-3 w-3" /></span>
                  درجة حرارة المياه الجوفية
                </div>
                <div className="font-mono text-lg font-bold text-rose-400">
                  {selectedGov.typicalTemp} <span className="text-xs text-slate-400">°C</span>
                </div>
                <span className="text-[9px] text-slate-500">حسب درجة حرارة التربة</span>
              </div>

              {/* GRACE-FO Telemetry */}
              <div className="bg-slate-950/60 p-3 rounded-xl border border-slate-800/50">
                <div className="text-[11px] text-slate-500 flex items-center gap-1.5 mb-1.5">
                  <span className="p-0.5 rounded bg-amber-500/10 text-amber-400"><Activity className="h-3 w-3" /></span>
                  رطوبة التربة (القمر الصناعي)
                </div>
                <div className="font-mono text-lg font-bold text-amber-400">
                  {selectedGov.surfaceSoilMoisture}%
                </div>
                <div className="flex items-center gap-1.5">
                  <span className={`w-1.5 h-1.5 rounded-full ${getMoistureRating(selectedGov.surfaceSoilMoisture).css}`}></span>
                  <span className="text-[9px] text-slate-500">{getMoistureRating(selectedGov.surfaceSoilMoisture).text}</span>
                </div>
              </div>

              {/* Gravity Anomaly */}
              <div className="bg-slate-950/60 p-3 rounded-xl border border-slate-800/50">
                <div className="text-[11px] text-slate-500 flex items-center gap-1.5 mb-1.5">
                  <span className="p-0.5 rounded bg-indigo-500/10 text-indigo-400"><Gauge className="h-3 w-3" /></span>
                  شذوذ السحب الأرضي (GRACE)
                </div>
                <div className="font-mono text-lg font-bold text-indigo-400">
                  {selectedGov.gravityAnomalyMgall} <span className="text-xs text-slate-400">mGal</span>
                </div>
                <span className="text-[9px] text-slate-500 flex items-center gap-1">
                  {selectedGov.gravityAnomalyMgall < 0 ? (
                    <span className="text-rose-400 flex items-center"><TrendingDown className="h-2.5 w-2.5 mr-0.5" /> تناقص الخزان</span>
                  ) : (
                    <span className="text-emerald-400 flex items-center"><TrendingUp className="h-2.5 w-2.5 mr-0.5" /> نمو الخزان</span>
                  )}
                </span>
              </div>

            </div>

            {/* Geological Formation detail */}
            <div className="mt-4 p-3 bg-slate-950/50 border border-slate-800/40 rounded-lg text-xs">
              <div className="text-slate-400 font-semibold mb-1 flex items-center gap-1">
                <Info className="h-3 w-3 text-teal-400" /> التكوين الجيولوجي الحاضن (Formation):
              </div>
              <p className="text-slate-200">{selectedGov.formationAr}</p>
              <p className="text-slate-400 text-[10px] font-mono mt-0.5" dir="ltr">{selectedGov.formationEn}</p>
            </div>

            {/* Buttons for dynamic Gemini analysis */}
            <div className="mt-6 flex flex-col sm:flex-row gap-3">
              <button
                onClick={() => generateAiReport(selectedGov)}
                disabled={isGeneratingReport}
                className="flex-1 bg-teal-500 hover:bg-teal-600 disabled:bg-slate-800 disabled:text-slate-500 text-slate-950 font-bold py-3 px-4 rounded-lg flex items-center justify-center gap-2 text-xs transition-colors"
              >
                {isGeneratingReport ? (
                  <>
                    <RefreshCw className="h-4 w-4 animate-spin" />
                    جاري توليد التحليل والاستشارة المائية...
                  </>
                ) : (
                  <>
                    <Bot className="h-4 w-4" />
                    تحليل "رافد" الهيدرولوجي الذكي (جدوى الآبار والاستمرارية)
                  </>
                )}
              </button>
            </div>

          </div>

          {/* AI GENERATED HYDROLOGICAL ANALYSIS BOARD */}
          {aiReport && (
            <div className="bg-slate-900/60 border border-teal-500/30 rounded-xl p-5 backdrop-blur-sm shadow-md animate-fade-in" id="ai-report-panel">
              <div className="flex items-center justify-between border-b border-slate-800/80 pb-3 mb-3">
                <div className="flex items-center gap-2">
                  <Bot className="h-5 w-5 text-teal-400" />
                  <h3 className="font-extrabold text-teal-300 text-sm">التقرير الاستشاري المطور لـ {selectedGov.nameAr}</h3>
                </div>
                <span className="text-[10px] bg-teal-500/20 text-teal-400 px-2 py-0.5 rounded-full font-mono">رافد AI المعزز</span>
              </div>
              
              <div className="text-xs text-slate-300 leading-relaxed font-sans whitespace-pre-wrap space-y-2 prose prose-invert max-w-none">
                {aiReport}
              </div>
            </div>
          )}

          {/* VISUAL CHART COMPARING DEEP WATER SYSTEMS */}
          <div className="bg-slate-900/40 border border-slate-800/80 rounded-xl p-5 backdrop-blur-sm" id="recharts-visuals">
            <h3 className="font-bold border-b border-slate-800 pb-2 mb-4 text-xs text-slate-400 flex items-center gap-2">
              <Activity className="h-4 w-4 text-teal-500" /> المقارنة الإقليمية: السحب السنوي الآمن (MCM) وتناقص المياه الجوفية
            </h3>

            <div className="h-[200px] w-full text-xs">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={iraqGovernoratesData.slice(0, 10)}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                  <XAxis dataKey="nameAr" stroke="#94a3b8" tick={{ fontSize: 10 }} />
                  <YAxis stroke="#94a3b8" tick={{ fontSize: 10 }} />
                  <Tooltip 
                    contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', color: '#f8fafc' }}
                    labelClassName="font-bold text-teal-400"
                  />
                  <Bar dataKey="safeAnnualExtractionMcm" fill="#0ea5e9" radius={[4, 4, 0, 0]}>
                    {iraqGovernoratesData.slice(0, 10).map((entry, index) => (
                      <Cell 
                        key={`cell-${index}`} 
                        fill={entry.id === selectedGov.id ? '#14b8a6' : '#0369a1'} 
                      />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </div>
            <div className="text-[10px] text-center text-slate-500 mt-2 font-medium">
              مقارنة لـ 10 محافظات: اللون <span className="text-teal-400 font-bold">الأخضر اللامع</span> يمثل المحافظة النشطة المحددة.
            </div>
          </div>

          {/* WATER CONSERVATION CHAT ASSISTANT COMPANION */}
          <div className="bg-slate-900/40 border border-slate-800/80 rounded-xl p-4 backdrop-blur-sm flex flex-col h-[400px]" id="sustainability-chat">
            <h3 className="font-semibold text-sm border-b border-slate-800/80 pb-2 mb-4 text-teal-400 flex items-center gap-2">
              <HelpCircle className="h-4 w-4" /> مستشار الاستدامة المائية والري (رافد الهيدرولوجي)
            </h3>

            {/* Chats Container */}
            <div className="flex-1 overflow-y-auto space-y-3 pr-1 text-xs mb-3">
              {chatMessages.map((msg, i) => (
                <div key={i} className={`flex gap-2.5 items-start ${msg.sender === 'user' ? 'flex-row-reverse' : ''}`}>
                  <div className={`h-7 w-7 rounded-lg flex items-center justify-center border shrink-0 ${
                    msg.sender === 'bot' 
                      ? 'bg-teal-500/10 border-teal-500/20 text-teal-400' 
                      : 'bg-indigo-500/10 border-indigo-500/20 text-indigo-400'
                  }`}>
                    {msg.sender === 'bot' ? <Bot className="h-4 w-4" /> : <User className="h-4 w-4" />}
                  </div>
                  <div className={`p-3 rounded-xl max-w-[85%] leading-relaxed ${
                    msg.sender === 'bot'
                      ? 'bg-slate-950/70 text-slate-200 border border-slate-800/40'
                      : 'bg-teal-500/15 text-slate-100 border border-teal-500/20'
                  }`}>
                    {msg.text}
                  </div>
                </div>
              ))}
              {isChatLoading && (
                <div className="flex gap-2.5 items-start">
                  <div className="h-7 w-7 rounded-lg bg-teal-500/10 border border-teal-500/20 text-teal-400 flex items-center justify-center animate-spin">
                    <RefreshCw className="h-3.5 w-3.5" />
                  </div>
                  <div className="p-3 bg-slate-950/70 border border-slate-800/40 rounded-xl text-slate-400 italic">
                    جاري التفكير وصياغة الاستجابة الهيدرولوجية...
                  </div>
                </div>
              )}
              <div ref={chatEndRef} />
            </div>

            {/* Quick Suggestions Buttons */}
            <div className="flex flex-wrap gap-1.5 mb-3">
              {quickQuestions.map((qq, idx) => (
                <button
                  key={idx}
                  onClick={() => handleSendMessage(undefined, qq.query)}
                  className="text-[10px] bg-slate-950/80 hover:bg-slate-900 border border-slate-850 px-2 py-1.5 rounded-md text-slate-400 hover:text-slate-300 transition-colors"
                >
                  {qq.label}
                </button>
              ))}
            </div>

            {/* Form submit input */}
            <form onSubmit={handleSendMessage} className="flex gap-2">
              <input
                type="text"
                placeholder="اسأل رافد الذكي عن المياه والري والآبار..."
                value={chatInput}
                onChange={(e) => setChatInput(e.target.value)}
                className="flex-1 bg-slate-950 border border-slate-800 rounded-lg px-3 py-2 text-xs text-slate-200 focus:outline-none focus:border-teal-500/60 transition-all placeholder:text-slate-600"
              />
              <button
                type="submit"
                className="bg-teal-500 hover:bg-teal-600 text-slate-950 p-2 rounded-lg transition-colors flex items-center justify-center font-bold"
              >
                <Send className="h-4 w-4" />
              </button>
            </form>
          </div>

        </section>

      </main>

      {/* Sustainable conservation footer banner */}
      <footer className="border-t border-slate-900 bg-slate-950 text-slate-500 py-6 text-center text-[10px] sm:text-xs">
        <div className="max-w-7xl mx-auto px-4 space-y-2">
          <p className="font-medium text-slate-400">© {new Date().getFullYear()} مرصد رافد للموارد والمياه الجوفية - جمهورية العراق.</p>
          <p className="max-w-md mx-auto text-slate-600 leading-relaxed">
            رافد هو منصة وطنية تجميعية لأعراض البحوث والدراسات الأكاديمية والمزارعين لتجنب تملح التربة وضمان ري مستدام.
          </p>
        </div>
      </footer>

    </div>
  );
}
