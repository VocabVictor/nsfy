use tauri::AppHandle;

use crate::{config, desktop_settings, tray};

#[tauri::command]
pub fn load_shared_config() -> Result<Option<config::StoredConfig>, String> {
    config::load_existing()
}

#[tauri::command]
pub fn save_shared_config(app: AppHandle, config: config::StoredConfig) -> Result<(), String> {
    config::save(&config)?;
    tray::apply_dnd(&app, config.do_not_disturb);
    Ok(())
}

#[tauri::command]
pub fn apply_desktop_settings(
    app: AppHandle,
    auto_start: bool,
    start_minimized: bool,
    dnd_shortcut: String,
    show_shortcut: String,
) -> Result<(), String> {
    let preferences = desktop_settings::DesktopPreferences {
        auto_start,
        start_minimized,
        dnd_shortcut,
        show_shortcut,
    };
    desktop_settings::register_shortcuts(&app, &preferences)?;
    desktop_settings::apply_autostart(&app, auto_start)
}

#[tauri::command]
pub fn export_config(include_tokens: bool) -> Result<String, String> {
    let mut config = config::load()?;
    if !include_tokens {
        for server in &mut config.servers {
            server.token = None;
        }
    }
    serde_json::to_string_pretty(&config).map_err(|error| error.to_string())
}

#[tauri::command]
pub fn import_config(content: String) -> Result<config::StoredConfig, String> {
    let config: config::StoredConfig =
        serde_json::from_str(&content).map_err(|error| format!("配置文件格式错误：{error}"))?;
    config::save(&config)?;
    Ok(config)
}

#[tauri::command]
pub fn reset_preferences() -> Result<(), String> {
    let mut current = config::load()?;
    let defaults = config::StoredConfig::default();
    current.popup_on_notify = defaults.popup_on_notify;
    current.notification_mode = defaults.notification_mode;
    current.popup_position = defaults.popup_position;
    current.layout_mode = defaults.layout_mode;
    current.window_behavior = defaults.window_behavior;
    current.do_not_disturb = defaults.do_not_disturb;
    current.dnd_allowed_priorities = defaults.dnd_allowed_priorities;
    current.advanced = defaults.advanced;
    config::save(&current)
}
