use std::env;
use std::fs::{self, File};
use std::io::{self, Read, Seek, SeekFrom};
use std::path::{Path, PathBuf};
use std::process::ExitCode;
use std::time::Instant;

const TAIL_BYTES: usize = 256 * 1024;
const MAX_FILES: usize = 512;

fn main() -> ExitCode {
    let args: Vec<_> = env::args_os().skip(1).collect();
    if args.len() != 1 || args[0] == "--help" || args[0] == "-h" {
        eprintln!("Usage: startup-smooth-preload <game-directory>");
        return if args.len() == 1 {
            ExitCode::SUCCESS
        } else {
            ExitCode::FAILURE
        };
    }

    match warm(Path::new(&args[0])) {
        Ok(()) => ExitCode::SUCCESS,
        Err(error) => {
            eprintln!("Preload failed: {error}");
            ExitCode::FAILURE
        }
    }
}

fn warm(game: &Path) -> io::Result<()> {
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

    for path in archives(game)?.into_iter().take(MAX_FILES) {
        match warm_tail(&path, &mut buffer) {
            Ok(count) => {
                bytes += count;
                warmed += 1;
            }
            Err(error) => eprintln!("Skipped {}: {error}", path.display()),
        }
    }

    println!(
        "Preloaded {warmed} JARs ({bytes} bytes) in {} ms",
        start.elapsed().as_millis()
    );
    Ok(())
}

fn archives(game: &Path) -> io::Result<Vec<PathBuf>> {
    let mut result = Vec::new();
    for directory in [game.join(".fabric/processedMods"), game.join("mods")] {
        let entries = match fs::read_dir(directory) {
            Ok(entries) => entries,
            Err(error) if error.kind() == io::ErrorKind::NotFound => continue,
            Err(error) => return Err(error),
        };
        let mut group = Vec::new();
        for entry in entries {
            let entry = entry?;
            if entry.file_type()?.is_file()
                && entry.path().extension().is_some_and(|ext| ext.eq_ignore_ascii_case("jar"))
            {
                group.push(entry.path());
            }
        }
        group.sort_unstable();
        result.extend(group);
    }
    Ok(result)
}

fn warm_tail(path: &Path, buffer: &mut [u8]) -> io::Result<usize> {
    let mut file = File::open(path)?;
    let length = file.metadata()?.len();
    let count = length.min(buffer.len() as u64) as usize;
    file.seek(SeekFrom::Start(length - count as u64))?;
    file.read_exact(&mut buffer[..count])?;
    Ok(count)
}
