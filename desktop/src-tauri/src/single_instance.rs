use std::fs;
use std::io::{Read, Write};
use std::net::{SocketAddr, TcpListener, TcpStream};
use std::path::PathBuf;
use std::time::Duration;
use tauri::AppHandle;

use crate::tray;

const WAKE_TOKEN: &[u8] = b"NSFY_SHOW_MAIN\n";
const WAKE_ACK: &[u8] = b"NSFY_OK";

fn port_file_path() -> PathBuf {
    std::env::temp_dir().join("nsfy-desktop-instance.port")
}

/// Attempts to signal an already-running `nsfy-desktop` instance to show its
/// main window. Returns `true` if an existing instance acknowledged the wake.
pub fn try_wake_existing() -> bool {
    let Ok(raw) = fs::read_to_string(port_file_path()) else {
        return false;
    };
    let Ok(port) = raw.trim().parse::<u16>() else {
        return false;
    };
    let addr = SocketAddr::from(([127, 0, 0, 1], port));
    let Ok(mut stream) = TcpStream::connect_timeout(&addr, Duration::from_millis(300)) else {
        return false;
    };
    let _ = stream.set_read_timeout(Some(Duration::from_millis(400)));
    let _ = stream.set_write_timeout(Some(Duration::from_millis(400)));
    if stream.write_all(WAKE_TOKEN).is_err() {
        return false;
    }
    let mut ack = [0u8; 16];
    matches!(stream.read(&mut ack), Ok(n) if &ack[..n] == WAKE_ACK)
}

/// Starts a loopback wake listener so subsequent launches focus this window
/// instead of spawning a duplicate background process.
pub fn start_listener(app: AppHandle) {
    let Ok(listener) = TcpListener::bind("127.0.0.1:0") else {
        return;
    };
    let Ok(local_addr) = listener.local_addr() else {
        return;
    };
    let _ = fs::write(port_file_path(), local_addr.port().to_string());

    std::thread::spawn(move || {
        for stream in listener.incoming().flatten() {
            handle_client(stream, &app);
        }
    });
}

fn handle_client(mut stream: TcpStream, app: &AppHandle) {
    let _ = stream.set_read_timeout(Some(Duration::from_millis(400)));
    let mut buf = [0u8; 32];
    if let Ok(n) = stream.read(&mut buf) {
        if buf[..n].starts_with(b"NSFY_SHOW_MAIN") {
            let _ = stream.write_all(WAKE_ACK);
            tray::show_main_window(app);
        }
    }
}
