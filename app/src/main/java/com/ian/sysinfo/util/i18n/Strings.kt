package com.ian.sysinfo.util.i18n

import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

enum class Lang { EN, ZH, RU, DE, JA, PT_BR, TH }

private val strings = mapOf(

    // ── Sections ──
    "section_performance" to mapOf(
        Lang.EN to "Performance & Kernel",
        Lang.ZH to "性能与内核",
        Lang.RU to "Производительность",
        Lang.DE to "Leistung & Kernel",
        Lang.JA to "パフォーマンスとカーネル",
        Lang.PT_BR to "Desempenho",
        Lang.TH to "ประสิทธิภาพ",
    ),
    "section_advanced" to mapOf(
        Lang.EN to "Advanced Utilities",
        Lang.ZH to "高级工具",
        Lang.RU to "Утилиты",
        Lang.DE to "Erweiterte Werkzeuge",
        Lang.JA to "高度なツール",
        Lang.PT_BR to "Ferramentas",
        Lang.TH to "เครื่องมือขั้นสูง",
    ),
    "section_network" to mapOf(
        Lang.EN to "Network",
        Lang.ZH to "网络",
        Lang.RU to "Сеть",
        Lang.DE to "Netzwerk",
        Lang.JA to "ネットワーク",
        Lang.PT_BR to "Rede",
        Lang.TH to "เครือข่าย",
    ),
    "section_root" to mapOf(
        Lang.EN to "Root Management",
        Lang.ZH to "Root管理",
        Lang.RU to "Управление Root",
        Lang.DE to "Root-Verwaltung",
        Lang.JA to "Root管理",
        Lang.PT_BR to "Gerenciamento Root",
        Lang.TH to "การจัดการ Root",
    ),

    // ── Android Enhancer ──
    "enhancer_title" to mapOf(
        Lang.EN to "Android Enhancer",
        Lang.ZH to "安卓增强器",
        Lang.RU to "Улучшатель",
        Lang.DE to "Android Verstärker",
        Lang.JA to "Androidエンハンサー",
        Lang.PT_BR to "Aprimorador",
        Lang.TH to "ตัวเพิ่มประสิทธิภาพ",
    ),
    "enhancer_sub" to mapOf(
        Lang.EN to "CPU/GPU/IO tuning",
        Lang.ZH to "CPU/GPU/IO调优",
        Lang.RU to "Тюнинг CPU/GPU/IO",
        Lang.DE to "CPU/GPU/IO Tuning",
        Lang.JA to "CPU/GPU/IOチューニング",
        Lang.PT_BR to "Afinação CPU/GPU/IO",
        Lang.TH to "ปรับแต่ง CPU/GPU/IO",
    ),
    "skip_cpu" to mapOf(
        Lang.EN to "Skip CPU",
        Lang.ZH to "跳过CPU",
        Lang.RU to "Пропустить CPU",
        Lang.DE to "CPU überspringen",
        Lang.JA to "CPUスキップ",
        Lang.PT_BR to "Pular CPU",
        Lang.TH to "ข้าม CPU",
    ),
    "skip_cpu_desc" to mapOf(
        Lang.EN to "Don't touch governor/freq",
        Lang.ZH to "不修改调速器/频率",
        Lang.RU to "Не трогать governor/частоту",
        Lang.DE to "Governor/Freq nicht ändern",
        Lang.JA to "ゲバーナー/周波数を変更しない",
        Lang.PT_BR to "Não alterar governor/freq",
        Lang.TH to "ไม่แตะ governor/freq",
    ),
    "skip_gpu" to mapOf(
        Lang.EN to "Skip GPU",
        Lang.ZH to "跳过GPU",
        Lang.RU to "Пропустить GPU",
        Lang.DE to "GPU überspringen",
        Lang.JA to "GPUスキップ",
        Lang.PT_BR to "Pular GPU",
        Lang.TH to "ข้าม GPU",
    ),
    "skip_gpu_desc" to mapOf(
        Lang.EN to "Don't touch GPU clock/voltage",
        Lang.ZH to "不修改GPU时钟/电压",
        Lang.RU to "Не трогать GPU частоту/напряжение",
        Lang.DE to "GPU Takt/Spannung nicht ändern",
        Lang.JA to "GPUクロック/電圧を変更しない",
        Lang.PT_BR to "Não alterar clock/voltage GPU",
        Lang.TH to "ไม่แตะ GPU clock/voltage",
    ),
    "skip_vm" to mapOf(
        Lang.EN to "Skip VM/LMK",
        Lang.ZH to "跳过VM/LMK",
        Lang.RU to "Пропустить VM/LMK",
        Lang.DE to "VM/LMK überspringen",
        Lang.JA to "VM/LMKスキップ",
        Lang.PT_BR to "Pular VM/LMK",
        Lang.TH to "ข้าม VM/LMK",
    ),
    "skip_vm_desc" to mapOf(
        Lang.EN to "Don't touch swappiness/dirty ratio",
        Lang.ZH to "不修改swappiness/dirty ratio",
        Lang.RU to "Не трогать swappiness/dirty ratio",
        Lang.DE to "Swappiness/Dirty Ratio nicht ändern",
        Lang.JA to "swappiness/dirty ratioを変更しない",
        Lang.PT_BR to "Não alterar swappiness/dirty ratio",
        Lang.TH to "ไม่แตะ swappiness/dirty ratio",
    ),

    // ── Flush RAM ──
    "flush_title" to mapOf(
        Lang.EN to "Flush RAM",
        Lang.ZH to "清理内存",
        Lang.RU to "Очистка RAM",
        Lang.DE to "RAM leeren",
        Lang.JA to "RAMフラッシュ",
        Lang.PT_BR to "Limpar RAM",
        Lang.TH to "ล้าง RAM",
    ),
    "flush_sub" to mapOf(
        Lang.EN to "Drop caches, free RAM",
        Lang.ZH to "释放缓存，释放内存",
        Lang.RU to "Сброс кэша, освободить RAM",
        Lang.DE to "Cache leeren, RAM freigeben",
        Lang.JA to "キャッシュ解放、RAM空き確保",
        Lang.PT_BR to "Liberar cache, liberar RAM",
        Lang.TH to "ปล่อยแคช ว่าง RAM",
    ),

    // ── DND Control ──
    "dnd_title" to mapOf(
        Lang.EN to "DND Control",
        Lang.ZH to "勿扰模式",
        Lang.RU to "Тихий режим",
        Lang.DE to "Störungsfrei",
        Lang.JA to "サイレントモード",
        Lang.PT_BR to "Modo Não Perturbe",
        Lang.TH to "โหมดห้ามรบกวน",
    ),
    "dnd_sub" to mapOf(
        Lang.EN to "Toggle, schedules, per-app",
        Lang.ZH to "开关、计划、按应用",
        Lang.RU to "Переключение, расписание",
        Lang.DE to "Schalten, Zeitplan, pro App",
        Lang.JA to "切替、スケジュール、アプリ別",
        Lang.PT_BR to "Alternar, agendar, por app",
        Lang.TH to "สลับ ตั้งเวลา ตามแอป",
    ),

    // ── Kernel Flasher ──
    "kernel_title" to mapOf(
        Lang.EN to "Kernel Flasher",
        Lang.ZH to "内核刷写器",
        Lang.RU to "Прошивка ядра",
        Lang.DE to "Kernel Flasher",
        Lang.JA to "カーネルフラッシャー",
        Lang.PT_BR to "Flasher de Kernel",
        Lang.TH to "ตัวแฟลชเคอร์เนล",
    ),
    "kernel_sub" to mapOf(
        Lang.EN to "Flash/backup/restore boot",
        Lang.ZH to "刷写/备份/恢复启动分区",
        Lang.RU to "Прошивка/бэкап/восстановление boot",
        Lang.DE to "Flash/Backup/Restore Boot",
        Lang.JA to "ブートのフラッシュ/バックアップ/復元",
        Lang.PT_BR to "Flash/backup/restore boot",
        Lang.TH to "แฟลช/สำรอง/กู้คืน boot",
    ),

    // ── Common buttons ──
    "btn_execute" to mapOf(
        Lang.EN to "Execute",
        Lang.ZH to "执行",
        Lang.RU to "Запуск",
        Lang.DE to "Ausführen",
        Lang.JA to "実行",
        Lang.PT_BR to "Executar",
        Lang.TH to "เรียกใช้",
    ),
    "btn_close" to mapOf(
        Lang.EN to "Close",
        Lang.ZH to "关闭",
        Lang.RU to "Закрыть",
        Lang.DE to "Schließen",
        Lang.JA to "閉じる",
        Lang.PT_BR to "Fechar",
        Lang.TH to "ปิด",
    ),
    "btn_done" to mapOf(
        Lang.EN to "Done",
        Lang.ZH to "完成",
        Lang.RU to "Готово",
        Lang.DE to "Fertig",
        Lang.JA to "完了",
        Lang.PT_BR to "Pronto",
        Lang.TH to "เสร็จ",
    ),
    "root_required" to mapOf(
        Lang.EN to "Root required",
        Lang.ZH to "需要Root",
        Lang.RU to "Нужен Root",
        Lang.DE to "Root nötig",
        Lang.JA to "Root必要",
        Lang.PT_BR to "Root necessário",
        Lang.TH to "ต้องการ Root",
    ),

    // ── Root Management ──
    "root_mgmt_title" to mapOf(
        Lang.EN to "Root Management",
        Lang.ZH to "Root管理",
        Lang.RU to "Управление Root",
        Lang.DE to "Root-Verwaltung",
        Lang.JA to "Root管理",
        Lang.PT_BR to "Gerenciamento Root",
        Lang.TH to "การจัดการ Root",
    ),
    "root_mgmt_sub" to mapOf(
        Lang.EN to "Module manager, app backup/restore",
        Lang.ZH to "模块管理、应用备份/恢复",
        Lang.RU to "Модули, бэкап/восстановление",
        Lang.DE to "Module, App-Backup/Restore",
        Lang.JA to "モジュール、アプリバックアップ/復元",
        Lang.PT_BR to "Gerenciar módulos, backup/restaurar apps",
        Lang.TH to "จัดการโมดูล สำรอง/กู้คืนแอป",
    ),

    // ── Script Runner ──
    "script_title" to mapOf(
        Lang.EN to "Script Runner",
        Lang.ZH to "脚本运行器",
        Lang.RU to "Запуск скриптов",
        Lang.DE to "Skript-Ausführer",
        Lang.JA to "スクリプトランナー",
        Lang.PT_BR to "Executar Scripts",
        Lang.TH to "รันสคริปต์",
    ),
    "script_sub" to mapOf(
        Lang.EN to "Execute shell scripts from /sdcard",
        Lang.ZH to "执行/sdcard中的shell脚本",
        Lang.RU to "Запуск shell-скриптов из /sdcard",
        Lang.DE to "Shell-Skripte aus /sdcard ausführen",
        Lang.JA to "sdcardのシェルスクリプトを実行",
        Lang.PT_BR to "Executar scripts shell do /sdcard",
        Lang.TH to "รันสคริปต์เชลล์จาก /sdcard",
    ),

    // ── DNS Changer ──
    "dns_title" to mapOf(
        Lang.EN to "DNS Changer",
        Lang.ZH to "DNS切换器",
        Lang.RU to "Смена DNS",
        Lang.DE to "DNS-Wechsler",
        Lang.JA to "DNSチェンジャー",
        Lang.PT_BR to "Trocar DNS",
        Lang.TH to "เปลี่ยน DNS",
    ),
    "dns_sub" to mapOf(
        Lang.EN to "Quick DNS switching",
        Lang.ZH to "快速切换DNS",
        Lang.RU to "Быстрая смена DNS",
        Lang.DE to "Schneller DNS-Wechsel",
        Lang.JA to "DNSクイック切替",
        Lang.PT_BR to "Alterar DNS rapidamente",
        Lang.TH to "สลับ DNS อย่างรวดเร็ว",
    ),

    // ── WiFi Password ──
    "wifi_password_title" to mapOf(
        Lang.EN to "WiFi Password Viewer",
        Lang.ZH to "WiFi密码查看器",
        Lang.RU to "Просмотр паролей WiFi",
        Lang.DE to "WiFi-Passwort-Viewer",
        Lang.JA to "WiFiパスワードビューア",
        Lang.PT_BR to "Visualizador de Senha WiFi",
        Lang.TH to "ตัวดูรหัสผ่าน WiFi",
    ),
    "wifi_password_sub" to mapOf(
        Lang.EN to "View saved WiFi passwords",
        Lang.ZH to "查看已保存的WiFi密码",
        Lang.RU to "Просмотр сохранённых паролей WiFi",
        Lang.DE to "Gespeicherte WiFi-Passwörter anzeigen",
        Lang.JA to "保存されたWiFiパスワードを表示",
        Lang.PT_BR to "Ver senhas WiFi salvas",
        Lang.TH to "ดูรหัสผ่าน WiFi ที่บันทึกไว้",
    ),

    // ── FPS Overlay ──
    "fps_overlay_title" to mapOf(
        Lang.EN to "FPS Overlay",
        Lang.ZH to "FPS悬浮窗",
        Lang.RU to "FPS Оверлей",
        Lang.DE to "FPS Overlay",
        Lang.JA to "FPSオーバーレイ",
        Lang.PT_BR to "FPS Overlay",
        Lang.TH to "FPS โอเวอร์เลย์",
    ),
    "fps_overlay_sub" to mapOf(
        Lang.EN to "Real-time FPS & system stats overlay",
        Lang.ZH to "实时FPS和系统状态悬浮窗",
        Lang.RU to "Наложение FPS и системной статистики",
        Lang.DE to "Echtzeit-FPS & Systemstatistiken Overlay",
        Lang.JA to "リアルタイムFPS＆システム統計オーバーレイ",
        Lang.PT_BR to "Overlay de FPS e estatísticas do sistema em tempo real",
        Lang.TH to "โอเวอร์เลย์ FPS และสถิติระบบเรียลไทม์",
    ),
)

private fun detectLang(): Lang {
    val locale: Locale = LocaleList.getDefault().let { list ->
        if (list.isEmpty) Locale.getDefault() else list[0]
    }
    return when (locale.language) {
        "zh" -> Lang.ZH
        "ru" -> Lang.RU
        "de" -> Lang.DE
        "ja" -> Lang.JA
        "pt" -> Lang.PT_BR
        "th" -> Lang.TH
        else -> Lang.EN
    }
}

@Composable
fun str(key: String): String {
    val lang = remember { detectLang() }
    return strings[key]?.get(lang) ?: strings[key]?.get(Lang.EN) ?: key
}
