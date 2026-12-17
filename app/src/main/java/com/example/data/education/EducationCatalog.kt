package com.example.data.education

import com.example.data.model.EconomicEvent
import com.example.data.model.ExchangeCode
import com.example.data.model.GlossaryTerm
import com.example.data.model.LessonModule
import com.example.data.model.QuizQuestion
import com.example.data.model.SimulatedBrokerHolding
import com.example.data.model.SimulatedBrokerProfile

object EducationCatalog {

    val lessons: List<LessonModule> = listOf(
        LessonModule(
            id = "lesson_market_basics",
            title = "NSE & BSE Market Fundamentals",
            category = "Fundamentals",
            durationMinutes = 5,
            difficulty = "Beginner",
            summary = "Understand how India's primary equity exchanges (NSE & BSE), NIFTY 50, SENSEX, order books, and settlement cycles (T+1) operate.",
            keyTakeaways = listOf(
                "Regular Indian equity market hours run 09:15 to 15:30 IST (Mon–Fri), preceded by a 09:00–09:15 pre-open price discovery window.",
                "NSE NIFTY 50 tracks 50 large liquid companies across sectors; BSE SENSEX tracks 30 bellwether companies.",
                "SEBI regulates exchanges, brokers, and investor protection; T+1 settlement delivers shares/funds the next business day."
            ),
            exampleScenario = "If you buy 10 shares of INFY on NSE at ₹1,550 via a limit order, your order sits in the NSE order book until a seller matches ₹1,550 or lower.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "What are the regular continuous trading hours for NSE and BSE equities?",
                    options = listOf("09:00 AM – 03:00 PM IST", "09:15 AM – 03:30 PM IST", "10:00 AM – 04:00 PM IST"),
                    correctIndex = 1,
                    explanation = "Continuous trading on NSE and BSE runs from 09:15 IST to 15:30 IST."
                )
            )
        ),
        LessonModule(
            id = "lesson_candlesticks",
            title = "Reading Candlesticks & Price Action",
            category = "Candlesticks",
            durationMinutes = 6,
            difficulty = "Beginner",
            summary = "Decode Open, High, Low, Close (OHLC) bars, wicks, Doji indecision, Hammers, and Engulfing patterns.",
            keyTakeaways = listOf(
                "Green (bullish) candles close above open; Red (bearish) candles close below open.",
                "Long lower wicks near support (Hammer) signal buying rejection of lower prices.",
                "Never trade a single candle in isolation—always verify trend context, support/resistance, and volume."
            ),
            exampleScenario = "After a 5-day pullback in HDFCBANK into a prior support zone, a high-volume Bullish Engulfing candle indicates buyers absorbing supply.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "What does a long lower shadow (wick) with a small body near the top of a candle typically show?",
                    options = listOf("Sellers drove price down, but buyers rejected lower levels", "Zero trading volume occurred", "Guaranteed reversal upward"),
                    correctIndex = 0,
                    explanation = "Long lower wicks represent intraday rejection of lower prices, though confirmation is still needed."
                )
            )
        ),
        LessonModule(
            id = "lesson_technical_analysis",
            title = "Indicators: RSI, MACD, EMA & VWAP",
            category = "Technical Analysis",
            durationMinutes = 8,
            difficulty = "Beginner",
            summary = "Learn how trend-following moving averages (EMA/SMA), momentum oscillators (RSI/MACD), and intraday VWAP complement price structure.",
            keyTakeaways = listOf(
                "EMAs react faster to recent price changes than SMAs; EMA 20/50 help gauge swing trend direction.",
                "RSI(14) above 70 flags overbought momentum (not an automatic sell!), and below 30 flags oversold conditions.",
                "VWAP represents volume-weighted fair value for intraday institutions."
            ),
            exampleScenario = "In a strong uptrend, RSI can stay between 55 and 75 for weeks. Using RSI 70 blindly as a short signal often hurts trend traders.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "Why does VWAP matter especially for intraday traders?",
                    options = listOf("It predicts quarterly earnings", "It measures the volume-weighted average price paid across the session", "It replaces stop-loss orders"),
                    correctIndex = 1,
                    explanation = "VWAP weights each price level by traded volume, acting as an institutional benchmark."
                )
            )
        ),
        LessonModule(
            id = "lesson_fundamental",
            title = "Fundamental Analysis Essentials",
            category = "Fundamentals",
            durationMinutes = 7,
            difficulty = "Beginner",
            summary = "Evaluate business quality using P/E ratio, ROE, Debt-to-Equity, Revenue Growth, and Free Cash Flow.",
            keyTakeaways = listOf(
                "Compare P/E ratios within the same sector (e.g., IT Services vs IT Services) rather than across unrelated industries.",
                "High Return on Equity (ROE) paired with low Debt-to-Equity indicates capital efficiency and balance-sheet resilience.",
                "Always read quarterly earnings announcements and promoter pledging disclosures on NSE/BSE."
            ),
            exampleScenario = "A bank cannot be valued by Debt-to-Equity the same way as an FMCG firm because deposits are a bank's raw material.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "When comparing P/E ratios, what is the best practice?",
                    options = listOf("Compare against peers in the same sector and historical averages", "Buy whichever stock has the lowest P/E globally", "Ignore earnings growth"),
                    correctIndex = 0,
                    explanation = "Sector peers share similar capital intensity and growth profiles, making P/E comparisons meaningful."
                )
            )
        ),
        LessonModule(
            id = "lesson_risk_management",
            title = "Position Sizing & Capital Preservation",
            category = "Risk Management",
            durationMinutes = 7,
            difficulty = "Essential",
            summary = "Master the 1%–2% risk-per-trade rule, stop-loss placement, Risk-to-Reward asymmetry, and drawdown math.",
            keyTakeaways = listOf(
                "A 50% account drawdown requires a +100% gain just to break even—protecting downside comes first.",
                "Position Size = (Account Capital x Risk %) / (Entry Price - Stop-Loss Price).",
                "Set a strict Maximum Daily Loss limit so one bad session never spirals into revenge trading."
            ),
            exampleScenario = "With ₹5,00,000 capital and 1% risk (₹5,000 max loss), if your stop-loss is ₹25 below entry, buy at most 200 shares.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "With ₹1,00,000 capital, 1% max risk (₹1,000), and a ₹20 stop-loss distance per share, how many shares should you buy?",
                    options = listOf("100 shares", "50 shares", "200 shares"),
                    correctIndex = 1,
                    explanation = "₹1,000 max risk / ₹20 risk per share = 50 shares."
                )
            )
        ),
        LessonModule(
            id = "lesson_psychology",
            title = "Trading Psychology & Avoiding Revenge Trades",
            category = "Psychology",
            durationMinutes = 6,
            difficulty = "Essential",
            summary = "Recognize FOMO, loss aversion, overconfidence after wins, and how journaling eliminates repeated behavioral mistakes.",
            keyTakeaways = listOf(
                "Pre-define your invalidation level BEFORE entering a trade to avoid moving stop-losses emotionally.",
                "Tag emotions (Calm, FOMO, Anxious, Revenge) in your Trading Journal to uncover hidden profit leaks.",
                "Probability thinking: any single trade has an uncertain outcome; edge only plays out over 30+ disciplined trades."
            ),
            exampleScenario = "Taking a double-sized trade immediately after two losses is classic revenge trading—ArthaAI's Max Daily Loss guard helps catch this.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "When should you decide your trade invalidation (stop-loss) price?",
                    options = listOf("Before placing the order", "Only after the stock drops 10%", "Never use stop-losses"),
                    correctIndex = 0,
                    explanation = "Pre-committing to an invalidation level removes emotional hesitation when price moves against you."
                )
            )
        ),
        LessonModule(
            id = "lesson_intraday",
            title = "Intraday Trading Mechanics & Costs",
            category = "Intraday",
            durationMinutes = 6,
            difficulty = "Intermediate",
            summary = "Understand liquidity, bid-ask spreads, slippage, STT/GST/brokerage impact, and why overtrading erodes edge.",
            keyTakeaways = listOf(
                "Focus on liquid NIFTY 50 stocks where bid-ask spreads and slippage are minimal.",
                "Brokerage, STT, exchange fees, and SEBI charges compound quickly if you take low-R:R scalps.",
                "Avoid the erratic first 5 minutes unless your strategy specifically accounts for opening volatility."
            ),
            exampleScenario = "A ₹0.50 round-trip friction on 1,000 shares costs ₹500 regardless of whether the trade wins or loses.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "Why do beginners lose most often in intraday trading?",
                    options = listOf("Overtrading, oversized leverage, and ignoring transaction costs", "Charts are too colorful", "Markets are open on Tuesdays"),
                    correctIndex = 0,
                    explanation = "Excessive trade frequency and oversized positions amplify slippage, fees, and emotional mistakes."
                )
            )
        ),
        LessonModule(
            id = "lesson_swing",
            title = "Swing Trading Multi-Day Trends",
            category = "Swing Trading",
            durationMinutes = 6,
            difficulty = "Intermediate",
            summary = "Capture multi-day to multi-week moves using daily trend alignment, ATR volatility stops, and sector rotation.",
            keyTakeaways = listOf(
                "Align daily chart direction with weekly support/resistance for higher-quality swing setups.",
                "Use 1.5x–2x ATR(14) for stop-loss buffers so normal daily noise does not prematurely stop you out.",
                "Watch upcoming earnings dates to avoid unintended overnight gap risk."
            ),
            exampleScenario = "Using 1.5 x ATR when ATR(14) is ₹32 gives a ₹48 volatility buffer below swing support.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "What is ATR (Average True Range) primarily used for in swing trading?",
                    options = listOf("Measuring price volatility to size volatility-adjusted stops", "Calculating dividends", "Detecting insider trades"),
                    correctIndex = 0,
                    explanation = "ATR measures average price range including gaps, helping traders avoid overly tight stops."
                )
            )
        ),
        LessonModule(
            id = "lesson_fno",
            title = "Futures & Options Risk Awareness (F&O)",
            category = "Derivatives",
            durationMinutes = 8,
            difficulty = "Advanced",
            summary = "Learn option Greeks (Delta, Theta, Vega), margin leverage risks, and SEBI's F&O risk disclosures for retail traders.",
            keyTakeaways = listOf(
                "SEBI studies show over 90% of individual F&O traders incur net losses after costs—education and paper testing come first.",
                "Option buyers face Theta (time decay) working against them every day price stays flat.",
                "Option sellers carry asymmetric tail-risk during unexpected gap moves unless hedged via defined-risk spreads."
            ),
            exampleScenario = "Buying out-of-the-money weekly calls right before a quiet weekend loses value rapidly due to Theta decay even if the index doesn't fall.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "Which Greek measures the rate at which an option loses value as expiration approaches?",
                    options = listOf("Delta", "Theta", "Gamma"),
                    correctIndex = 1,
                    explanation = "Theta quantifies time decay—critical for anyone studying options."
                )
            )
        ),
        LessonModule(
            id = "lesson_forex_crypto",
            title = "Forex & Crypto Market Structure Overview",
            category = "Global Markets",
            durationMinutes = 5,
            difficulty = "Beginner",
            summary = "Understand 24/7 crypto liquidity, global forex sessions, and Indian regulatory/tax rules before expanding beyond NSE/BSE.",
            keyTakeaways = listOf(
                "Unlike NSE/BSE (09:15–15:30 IST), crypto trades 24/7 and spot forex runs 24/5 across Sydney, Tokyo, London, and NY.",
                "In India, cross-currency and crypto derivatives face strict RBI/FEMA and VDA tax regulations—verify legal compliance first.",
                "Higher 24/7 volatility in crypto demands smaller position sizes and wider ATR-based risk buffers."
            ),
            exampleScenario = "Weekend crypto liquidity is thinner than weekday US/EU overlap hours, leading to sharper wick spikes.",
            quiz = listOf(
                QuizQuestion(
                    prompt = "How do Indian equity hours compare with global crypto markets?",
                    options = listOf("NSE/BSE have fixed IST weekday hours; crypto trades 24/7", "Both close on Saturday", "Crypto only trades during IST"),
                    correctIndex = 0,
                    explanation = "NSE/BSE follow fixed IST exchange sessions whereas crypto spot markets run continuously."
                )
            )
        )
    )

    val glossary: List<GlossaryTerm> = listOf(
        GlossaryTerm("OHLC", "Price Data", "Open, High, Low, and Close prices for a given timeframe bar.", "A daily candle summarizes all trades between 09:15 and 15:30 IST into OHLC."),
        GlossaryTerm("RSI (14)", "Momentum", "Relative Strength Index (0–100) measuring speed and magnitude of recent price gains vs losses.", "RSI >= 70 indicates stretched bullish momentum; <= 30 indicates oversold momentum."),
        GlossaryTerm("MACD", "Momentum", "Moving Average Convergence Divergence: difference between 12-EMA and 26-EMA compared against a 9-EMA signal line.", "Positive histogram bars mean bullish momentum is expanding."),
        GlossaryTerm("VWAP", "Volume", "Volume-Weighted Average Price—the average price weighted by volume traded during the session.", "Price holding above VWAP signals intraday buyer control."),
        GlossaryTerm("ATR", "Volatility", "Average True Range—average bar-to-bar range including overnight gaps.", "Used to avoid placing stop-losses inside normal noise."),
        GlossaryTerm("ADX", "Trend Strength", "Average Directional Index (0–100) measuring trend strength regardless of up/down direction.", "ADX > 25 signals a trending market; < 20 signals range-bound chop."),
        GlossaryTerm("Bollinger Bands", "Volatility", "20-period SMA +/- 2 standard deviations showing volatility expansion and contraction.", "Narrow bands (squeeze) often precede strong directional moves."),
        GlossaryTerm("Fibonacci Retracement", "Structure", "Key pullback ratios (38.2%, 50%, 61.8%) measured between a swing low and swing high.", "Traders watch the 50%–61.8% zone for potential pullback support."),
        GlossaryTerm("Stop-Loss", "Risk", "Pre-planned exit price that caps maximum loss if a trade thesis is invalidated.", "Exiting at ₹1,470 on a ₹1,500 entry limits loss to ₹30/share."),
        GlossaryTerm("Risk-to-Reward (R:R)", "Risk", "Ratio comparing potential target gain to stop-loss risk.", "A 1:2.5 R:R means risking ₹1,000 to target ₹2,500."),
        GlossaryTerm("Drawdown", "Risk", "Percentage drop from an account's peak equity to a subsequent trough.", "A ₹1,00,000 account dropping to ₹85,000 has a 15% drawdown."),
        GlossaryTerm("Slippage", "Execution", "Difference between expected order price and actual fill price in fast or illiquid markets.", "Market orders in thin mid-caps suffer higher slippage than limit orders."),
        GlossaryTerm("SEBI", "Regulation", "Securities and Exchange Board of India—regulator overseeing Indian capital markets and brokers.", "Only SEBI-registered Research Analysts or Investment Advisers may give personalized advice."),
        GlossaryTerm("T+1 Settlement", "Operations", "Trade plus 1 business day cycle for shares and funds settlement on NSE/BSE.", "Shares bought on Monday settle to Demat on Tuesday."),
        GlossaryTerm("Sharpe Ratio", "Quant", "Excess return per unit of portfolio volatility; measures risk-adjusted consistency.", "Higher Sharpe indicates smoother returns per unit of risk."),
        GlossaryTerm("Walk-Forward Validation", "Quant", "Backtesting method that trains parameters on past windows and evaluates strictly on unseen future windows.", "Prevents look-ahead bias and curve-fitting.")
    )

    val economicCalendar: List<EconomicEvent> = listOf(
        EconomicEvent("Bi-Monthly", "RBI MPC Repo Rate Decision", "Monetary Policy", "HIGH", "Reserve Bank of India policy rate & liquidity stance—impacts Nifty Bank, NBFCs, and rate-sensitive autos/realty."),
        EconomicEvent("Monthly (12th)", "India CPI Inflation Print", "Macro", "HIGH", "Consumer Price Index release driving bond yields and RBI rate expectations."),
        EconomicEvent("Monthly (1st)", "India Manufacturing & Services PMI", "Macro", "MEDIUM", "S&P Global PMI survey tracking domestic industrial expansion."),
        EconomicEvent("Quarterly", "NSE Nifty 50 Earnings Season", "Corporate Earnings", "HIGH", "TCS, Infosys, HDFC Bank, Reliance, and ICICI Bank quarterly results drive index volatility."),
        EconomicEvent("Monthly", "US FOMC Rate Decision", "Global Macro", "HIGH", "Federal Reserve policy shifts impact FII/FPI equity flows into Indian markets.")
    )

    val simulatedBrokers: List<SimulatedBrokerProfile> = listOf(
        SimulatedBrokerProfile(
            id = "zerodha_kite",
            name = "Zerodha Kite Connect (Read-Only Sim)",
            authProtocol = "OAuth 2.0 Request Token -> Checksum Session",
            supportedScopes = listOf("Read Holdings", "Read Positions", "Read Order History", "Import Trades to Journal"),
            isConnected = true,
            liveExecutionDisabledReason = "Live order placement is disabled by default pending SEBI broker compliance, API secret vaulting, and user confirmation review."
        ),
        SimulatedBrokerProfile(
            id = "upstox_api",
            name = "Upstox v2 API (Read-Only Sim)",
            authProtocol = "OAuth 2.0 Authorization Code -> Bearer Token",
            supportedScopes = listOf("Read Portfolio Holdings", "Read Intraday Positions", "Sync Historical Trades"),
            isConnected = false,
            liveExecutionDisabledReason = "Live order placement is disabled by default. Configure read-only OAuth credentials securely on a backend proxy before production use."
        )
    )

    val sampleSimulatedHoldings: List<SimulatedBrokerHolding> = listOf(
        SimulatedBrokerHolding("RELIANCE", ExchangeCode.NSE, 12, 2890.0, "CNC (Simulated Preview)"),
        SimulatedBrokerHolding("TCS", ExchangeCode.NSE, 6, 3940.0, "CNC (Simulated Preview)"),
        SimulatedBrokerHolding("HDFCBANK", ExchangeCode.NSE, 18, 1625.0, "CNC (Simulated Preview)")
    )
}
