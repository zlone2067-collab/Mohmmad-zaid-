package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी (Hindi)"),
    ARABIC("ar", "العربية (Arabic)"),
    SPANISH("es", "Español (Spanish)")
}

data class LocalizedLabels(
    val appName: String = "EduSphere Pro",
    val tagline: String = "One Platform. Every School.",
    val developedBy: String = "Developed by Mohammad Zaid",
    val dashboard: String = "Dashboard",
    val schools: String = "Schools",
    val directory: String = "Directory",
    val attendance: String = "Attendance",
    val fees: String = "Fees",
    val exams: String = "Exams",
    val sports: String = "Sports",
    val schedule: String = "Schedule",
    val notices: String = "Notices",
    val reports: String = "Reports",
    val settings: String = "Settings",
    val signIn: String = "Sign In",
    val signOut: String = "Sign Out",
    val submitAttendance: String = "Submit & Finalize Attendance",
    val allModules: String = "All Modules",
    val globalSearchHint: String = "Global search: students, staff, invoices, sports..."
)

fun labelsForLanguage(language: AppLanguage): LocalizedLabels = when (language) {
    AppLanguage.ENGLISH -> LocalizedLabels()
    AppLanguage.HINDI -> LocalizedLabels(
        tagline = "एक मंच। हर विद्यालय।",
        developedBy = "मोहम्मद ज़ैद द्वारा विकसित",
        dashboard = "डैशबोर्ड",
        schools = "विद्यालय",
        directory = "निर्देशिका",
        attendance = "उपस्थिति",
        fees = "शुल्क",
        exams = "परीक्षाएँ",
        sports = "खेलकूद",
        schedule = "समय-सारणी",
        notices = "सूचनाएँ",
        reports = "रिपोर्ट",
        settings = "सेटिंग्स",
        signIn = "साइन इन",
        signOut = "साइन आउट",
        submitAttendance = "उपस्थिति सबमिट व लॉक करें",
        allModules = "सभी मॉड्यूल",
        globalSearchHint = "खोजें: छात्र, शिक्षक, शुल्क, खेल..."
    )
    AppLanguage.ARABIC -> LocalizedLabels(
        tagline = "منصة واحدة. لكل مدرسة.",
        developedBy = "تطوير محمد زيد",
        dashboard = "لوحة التحكم",
        schools = "المدارس",
        directory = "الدليل",
        attendance = "الحضور",
        fees = "الرسوم",
        exams = "الاختبارات",
        sports = "الرياضة",
        schedule = "الجدول",
        notices = "الإعلانات",
        reports = "التقارير",
        settings = "الإعدادات",
        signIn = "تسجيل الدخول",
        signOut = "تسجيل الخروج",
        submitAttendance = "إرسال واعتماد الحضور",
        allModules = "جميع الوحدات",
        globalSearchHint = "بحث شامل: الطلاب، المعلمين، الرسوم، الرياضة..."
    )
    AppLanguage.SPANISH -> LocalizedLabels(
        tagline = "Una Plataforma. Cada Escuela.",
        developedBy = "Desarrollado por Mohammad Zaid",
        dashboard = "Panel",
        schools = "Escuelas",
        directory = "Directorio",
        attendance = "Asistencia",
        fees = "Pagos",
        exams = "Exámenes",
        sports = "Deportes",
        schedule = "Horario",
        notices = "Avisos",
        reports = "Informes",
        settings = "Ajustes",
        signIn = "Iniciar Sesión",
        signOut = "Cerrar Sesión",
        submitAttendance = "Enviar y Finalizar Asistencia",
        allModules = "Todos los Módulos",
        globalSearchHint = "Búsqueda global: estudiantes, personal, pagos..."
    )
}

val LocalAppLabels = staticCompositionLocalOf { LocalizedLabels() }
