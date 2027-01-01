package com.krooty.app.sms

data class BankDefinition(
    val id: String,
    val nameAr: String,
    val shortCode: String,
    val colorHex: Long,
    val aliases: List<String>,
    val isPrimary: Boolean = false
)

object SupportedBanks {

    // User's 5 primary banks first, followed by other major Egyptian banks
    val all: List<BankDefinition> = listOf(
        BankDefinition(
            id = "abk",
            nameAr = "الأهلي الكويتي (ABK)",
            shortCode = "ABK",
            colorHex = 0xFF003B71,
            aliases = listOf(
                "ABK", "ABK-EG", "ABK_EG", "ABK-EGYPT", "ABKEGYPT",
                "AL AHLI BANK OF KUWAIT", "AHLI KUWAIT", "ABK EGYPT",
                "الأهلي الكويتي", "الاهلي الكويتي"
            ),
            isPrimary = true
        ),
        BankDefinition(
            id = "hdb",
            nameAr = "بنك التعمير والإسكان (HDB)",
            shortCode = "HDB",
            colorHex = 0xFF005B9F,
            aliases = listOf(
                "HDB", "HDBANK", "HDB-EG", "HDB_EG", "HDBEGYPT", "HD BANK",
                "HOUSING & DEVELOPMENT", "HOUSING AND DEVELOPMENT",
                "التعمير والإسكان", "التعمير والاسكان", "تعمير واسكان"
            ),
            isPrimary = true
        ),
        BankDefinition(
            id = "bdc",
            nameAr = "بنك القاهرة (BDC)",
            shortCode = "BDC",
            colorHex = 0xFFB71C1C,
            aliases = listOf(
                "BDC", "BDC-EG", "BDC_EG", "BDCEGYPT", "BANQUEDUCAIRE",
                "BANQUE DU CAIRE", "BANK OF CAIRO", "QAHERA",
                "بنك القاهرة", "بنك القاهره"
            ),
            isPrimary = true
        ),
        BankDefinition(
            id = "cae",
            nameAr = "كريدي أجريكول (CAE)",
            shortCode = "CAE",
            colorHex = 0xFF007A5E,
            aliases = listOf(
                "CAE", "CA-EG", "CA_EG", "CA EGYPT", "CAEGYPT",
                "CREDITAGRICOLE", "CREDIT AGRICOLE", "CREDIT-AGRICOLE",
                "CRÉDIT AGRICOLE", "AGRICOLE",
                "كريدي أجريكول", "كريدي اجريكول", "كريدى اجريكول", "كريدي اجريكول مصر"
            ),
            isPrimary = true
        ),
        BankDefinition(
            id = "nxt",
            nameAr = "بنك نكست (NXT)",
            shortCode = "NXT",
            colorHex = 0xFF5B21B6,
            aliases = listOf(
                "NXT", "BANKNXT", "BANK NXT", "BANK-NXT", "NXT-EG", "NXTEGYPT",
                "AIBANK", "AIB", "AI BANK", "ARAB INVESTMENT BANK",
                "بنك نكست", "نكست", "الاستثمار العربي"
            ),
            isPrimary = true
        ),
        BankDefinition(
            id = "adcb",
            nameAr = "بنك أبوظبي التجاري (ADCB)",
            shortCode = "ADCB",
            colorHex = 0xFF9B1C1C,
            aliases = listOf(
                "8159", "ADCB", "ADCB-EG", "ADCB_EG", "ADCBEGYPT", "ADCB EGYPT",
                "ABU DHABI COMMERCIAL", "أبوظبي التجاري", "ابوظبي التجاري", "ابو ظبي التجاري"
            ),
            isPrimary = true
        ),
        // Additional Egyptian banks supported out of the box
        BankDefinition(
            id = "nbe",
            nameAr = "البنك الأهلي المصري (NBE)",
            shortCode = "NBE",
            colorHex = 0xFF006B3F,
            aliases = listOf("NBE", "ALAHLY", "AHLY", "البنك الأهلي المصري", "البنك الاهلي المصري", "البنك الأهلي", "البنك الاهلي")
        ),
        BankDefinition(
            id = "bm",
            nameAr = "بنك مصر",
            shortCode = "BM",
            colorHex = 0xFF8B1E3F,
            aliases = listOf("BANQUEMISR", "BANQUE MISR", "BM", "BMISR", "بنك مصر")
        ),
        BankDefinition(
            id = "cib",
            nameAr = "CIB",
            shortCode = "CIB",
            colorHex = 0xFF0057A8,
            aliases = listOf("CIB", "CIBEGYPT", "CIB-EG", "CIB EGYPT", "التجاري الدولي")
        ),
        BankDefinition(
            id = "qnb",
            nameAr = "QNB",
            shortCode = "QNB",
            colorHex = 0xFF6A1B4D,
            aliases = listOf("QNB", "QNBALAHLI", "QNB ALAHLI", "QNB-EG", "QNB BEBASTTA", "بيبساطة")
        ),
        BankDefinition(
            id = "hsbc",
            nameAr = "HSBC",
            shortCode = "HSBC",
            colorHex = 0xFFDB0011,
            aliases = listOf("HSBC", "HSBCEGYPT", "HSBC-EG", "HSBC EGYPT")
        ),
        BankDefinition(
            id = "adib",
            nameAr = "مصرف أبوظبي الإسلامي (ADIB)",
            shortCode = "ADIB",
            colorHex = 0xFF004C97,
            aliases = listOf("ADIB", "ADIB-EG", "أبوظبي الإسلامي", "ابوظبي الاسلامي")
        ),
        BankDefinition(
            id = "enbd",
            nameAr = "الإمارات دبي الوطني (ENBD)",
            shortCode = "ENBD",
            colorHex = 0xFF0033A0,
            aliases = listOf("ENBD", "EMIRATESNBD", "EMIRATES NBD", "الإمارات دبي الوطني")
        ),
        BankDefinition(
            id = "fab",
            nameAr = "FABMISR",
            shortCode = "FAB",
            colorHex = 0xFF00205B,
            aliases = listOf("FABMISR", "FAB", "FAB-EG", "أبوظبي الأول", "ابوظبي الاول")
        ),
        BankDefinition(
            id = "alex",
            nameAr = "بنك الإسكندرية",
            shortCode = "ALEX",
            colorHex = 0xFFE65100,
            aliases = listOf("ALEXBANK", "ALEX BANK", "ALEX-EG", "بنك الإسكندرية", "بنك الاسكندرية")
        ),
        BankDefinition(
            id = "other",
            nameAr = "بنك آخر",
            shortCode = "CARD",
            colorHex = 0xFF455A64,
            aliases = emptyList()
        )
    )

    val primaryBanks: List<BankDefinition> get() = all.filter { it.isPrimary }

    fun findById(id: String): BankDefinition? = all.firstOrNull { it.id.equals(id, ignoreCase = true) }

    fun findMatchingBank(
        sender: String,
        body: String,
        customAliases: Map<String, String> = emptyMap()
    ): BankDefinition? {
        val cleanSender = sender.trim().uppercase()
        val cleanBody = body.uppercase()

        // 1. Check user-defined custom sender aliases first
        customAliases.forEach { (alias, bankId) ->
            val normalizedAlias = alias.trim().uppercase()
            if (normalizedAlias.isNotEmpty() && cleanSender.contains(normalizedAlias)) {
                return findById(bankId)
            }
        }

        // 2. Match sender ID strictly
        for (bank in all) {
            if (bank.id == "other") continue
            for (alias in bank.aliases) {
                val up = alias.uppercase()
                if (cleanSender == up || (up.length >= 3 && cleanSender.contains(up))) {
                    return bank
                }
            }
        }

        // 3. Fallback: match bank name inside message body (skip numeric-only sender codes like 8159
        //    so a card ending in 8159 from another bank is never misidentified as ADCB)
        for (bank in all) {
            if (bank.id == "other") continue
            for (alias in bank.aliases) {
                val up = alias.uppercase()
                if (up.length >= 3 && !up.all { it.isDigit() }) {
                    val boundaryRegex = Regex("(^|[^A-Z0-9])${Regex.escape(up)}([^A-Z0-9]|$)")
                    if (boundaryRegex.containsMatchIn(cleanBody) || body.contains(alias, ignoreCase = true)) {
                        return bank
                    }
                }
            }
        }

        return null
    }
}
