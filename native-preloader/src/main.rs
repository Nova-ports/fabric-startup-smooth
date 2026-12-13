use std::env;
use std::fs::{self, File};
use std::io::{self, Read, Seek, SeekFrom};
use std::path::{Path, PathBuf};
use std::process::ExitCode;
use std::time::{Duration, Instant};

const TAIL_BYTES: usize = 256 * 1024;
const MAX_FILES: usize = 512;

fn main() -> ExitCode {
    let args: Vec<_> = env::args_os().skip(1).collect();
    let (game, during_startup) = match args.as_slice() {
        [help] if help == "--help" || help == "-h" => {
            println!("Usage: startup-smooth-preload <game-directory>");
            return ExitCode::SUCCESS;
        }
        [game] => (game, false),
        [mode, game] if mode == "--during-startup" => (game, true),
        _ => {
            eprintln!("Usage: startup-smooth-preload <game-directory>");
            return ExitCode::FAILURE;
        }
    };

    match warm(Path::new(game), during_startup) {
        Ok(()) => ExitCode::SUCCESS,
        Err(error) => {
            eprintln!("Preload failed: {error}");
            ExitCode::FAILURE
        }
    }
}

fn warm(game: &Path, during_startup: bool) -> io::Result<()> {
    if !game.is_dir() {
        return Err(io::Error::new(
            io::ErrorKind::NotFound,
            "game directory does not exist",
        ));
    }

    let start = Instant::now();
    let mut buffer = vec![0; TAIL_BYTES];
    let mut warmed = 0;
    let mut bytes = 0;

    let limit = if during_startup { 20 } else { MAX_FILES };
    for path in archives(game, during_startup)?.into_iter().take(limit) {
        if during_startup && start.elapsed() >= Duration::from_secs(2) {
            break;
        }
        match warm_tail(&path, &mut buffer) {
            Ok(count) => {
                bytes += count;
                warmed += 1;
            }
            Err(error) => eprintln!("Skipped {}: {error}", path.display()),
        }
    }

    println!(
        "Preloaded {warmed} archives ({bytes} bytes) in {} ms",
        start.elapsed().as_millis()
    );
    Ok(())
}

fn archives(game: &Path, during_startup: bool) -> io::Result<Vec<PathBuf>> {
    let mut result = Vec::new();
    let mut groups = vec![(".fabric/processedMods", "jar"), ("mods", "jar")];
    if during_startup {
        groups.insert(0, ("resourcepacks", "zip"));
    }
    for (directory, extension) in groups {
        let mut group = Vec::new();
        let depth = if extension == "zip" { 2 } else { 0 };
        collect_archives(&game.join(directory), extension, depth, &mut group)?;
        group.sort_unstable();
        result.extend(group);
    }
    Ok(result)
}

fn collect_archives(
    directory: &Path,
    extension: &str,
    depth: usize,
    output: &mut Vec<PathBuf>,
) -> io::Result<()> {
    let entries = match fs::read_dir(directory) {
        Ok(entries) => entries,
        Err(error) if error.kind() == io::ErrorKind::NotFound => return Ok(()),
        Err(error) => return Err(error),
    };
    for entry in entries {
        let entry = entry?;
        let kind = entry.file_type()?;
        let path = entry.path();
        if kind.is_file() && path.extension().is_some_and(|ext| ext.eq_ignore_ascii_case(extension)) {
            output.push(path);
        } else if depth > 0 && kind.is_dir() {
            collect_archives(&path, extension, depth - 1, output)?;
        }
    }
    Ok(())
}

fn warm_tail(path: &Path, buffer: &mut [u8]) -> io::Result<usize> {
    let mut file = File::open(path)?;
    let length = file.metadata()?.len();
    let count = length.min(buffer.len() as u64) as usize;
    file.seek(SeekFrom::Start(length - count as u64))?;
    file.read_exact(&mut buffer[..count])?;
    Ok(count)
}
