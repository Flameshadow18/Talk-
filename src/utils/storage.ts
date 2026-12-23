import { SpeechLibraryBackup, SpeechTalk } from '../types/speech';

const STORAGE_TALKS_KEY = 'orateurmind_talks_v1';
const STORAGE_DARK_MODE_KEY = 'fil_dorateur_dark_mode';
const STORAGE_GEMINI_API_KEY = 'orateurmind_gemini_api_key';
const STORAGE_GEMINI_IMAGE_MODEL = 'orateurmind_gemini_image_model';
const STORAGE_DEMO_PURGED_KEY = 'orateurmind_demo_purged_v1';
const LEGACY_DEMO_TALK_ID = 'demo-qui-est-votre-dieu';

export const DEFAULT_GEMINI_IMAGE_MODEL = 'gemini-2.5-flash-image';

export function loadTalks(): SpeechTalk[] {
  try {
    const raw = localStorage.getItem(STORAGE_TALKS_KEY);
    if (!raw) {
      localStorage.setItem(STORAGE_DEMO_PURGED_KEY, 'true');
      return [];
    }
    const parsed = JSON.parse(raw) as unknown;
    if (!Array.isArray(parsed)) {
      return [];
    }
    const talks = parsed as SpeechTalk[];
    const alreadyPurged = localStorage.getItem(STORAGE_DEMO_PURGED_KEY) === 'true';
    if (!alreadyPurged) {
      const cleaned = talks.filter((t) => t.id !== LEGACY_DEMO_TALK_ID);
      localStorage.setItem(STORAGE_DEMO_PURGED_KEY, 'true');
      if (cleaned.length !== talks.length) {
        saveTalks(cleaned);
      }
      return cleaned;
    }
    return talks;
  } catch {
    return [];
  }
}

export function saveTalks(talks: SpeechTalk[]): void {
  try {
    localStorage.setItem(STORAGE_TALKS_KEY, JSON.stringify(talks));
  } catch {
    // Quota plein (ex: trop de grandes images) : ignorer silencieusement ici.
  }
}

export function loadDarkMode(): boolean {
  try {
    return localStorage.getItem(STORAGE_DARK_MODE_KEY) === 'true';
  } catch {
    return false;
  }
}

export function saveDarkMode(isDark: boolean): void {
  try {
    localStorage.setItem(STORAGE_DARK_MODE_KEY, isDark ? 'true' : 'false');
  } catch {
    // Ignore storage errors
  }
}

export function loadGeminiApiKey(): string {
  try {
    return (localStorage.getItem(STORAGE_GEMINI_API_KEY) ?? '').trim();
  } catch {
    return '';
  }
}

export function saveGeminiApiKey(apiKey: string): void {
  try {
    const trimmed = apiKey.trim();
    if (trimmed) {
      localStorage.setItem(STORAGE_GEMINI_API_KEY, trimmed);
    } else {
      localStorage.removeItem(STORAGE_GEMINI_API_KEY);
    }
  } catch {
    // Ignore storage errors
  }
}

export function clearGeminiApiKey(): void {
  try {
    localStorage.removeItem(STORAGE_GEMINI_API_KEY);
  } catch {
    // Ignore storage errors
  }
}

export function loadGeminiImageModel(): string {
  try {
    const saved = (localStorage.getItem(STORAGE_GEMINI_IMAGE_MODEL) ?? '').trim();
    return saved || DEFAULT_GEMINI_IMAGE_MODEL;
  } catch {
    return DEFAULT_GEMINI_IMAGE_MODEL;
  }
}

export function saveGeminiImageModel(model: string): void {
  try {
    const trimmed = model.trim() || DEFAULT_GEMINI_IMAGE_MODEL;
    localStorage.setItem(STORAGE_GEMINI_IMAGE_MODEL, trimmed);
  } catch {
    // Ignore storage errors
  }
}

export function exportLibraryJson(talks: SpeechTalk[]): string {
  const backup: SpeechLibraryBackup = {
    version: 1,
    exportedAt: Date.now(),
    talks,
  };
  return JSON.stringify(backup, null, 2);
}

export function parseLibraryJson(rawJson: string): SpeechTalk[] {
  const parsed = JSON.parse(rawJson) as unknown;
  if (Array.isArray(parsed)) {
    return parsed as SpeechTalk[];
  }
  if (
    parsed &&
    typeof parsed === 'object' &&
    'talks' in parsed &&
    Array.isArray((parsed as SpeechLibraryBackup).talks)
  ) {
    return (parsed as SpeechLibraryBackup).talks;
  }
  throw new Error('Format JSON non reconnu.');
}

export function downloadTextFile(filename: string, content: string, mime: string): void {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

export function formatSeconds(totalSeconds: number): string {
  const abs = Math.max(0, Math.floor(Math.abs(totalSeconds)));
  const m = Math.floor(abs / 60);
  const s = abs % 60;
  const sign = totalSeconds < 0 ? '-' : '';
  return `${sign}${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

export function formatRelativeDate(timestamp: number): string {
  try {
    return new Intl.DateTimeFormat('fr-FR', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    }).format(new Date(timestamp));
  } catch {
    return '';
  }
}

export async function compressImageFileToDataUrl(file: File, maxDim = 1024): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Lecture image impossible'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Format image non pris en charge'));
      img.onload = () => {
        const ratio = Math.min(1, maxDim / Math.max(img.width, img.height));
        const w = Math.max(1, Math.round(img.width * ratio));
        const h = Math.max(1, Math.round(img.height * ratio));
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          reject(new Error('Canvas indisponible'));
          return;
        }
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL('image/jpeg', 0.82));
      };
      img.src = String(reader.result);
    };
    reader.readAsDataURL(file);
  });
}
