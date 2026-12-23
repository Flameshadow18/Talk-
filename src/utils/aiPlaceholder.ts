export type IllustrationStyleId =
  | 'SOFT_WATERCOLOR'
  | 'CLEAN_EDITORIAL'
  | 'MINIMAL_DIAGRAM'
  | 'WARM_NATURAL';

export interface IllustrationStyle {
  id: IllustrationStyleId;
  label: string;
  bgStart: string;
  bgEnd: string;
  accent: string;
  secondary: string;
}

export const ILLUSTRATION_STYLES: IllustrationStyle[] = [
  {
    id: 'SOFT_WATERCOLOR',
    label: 'Aquarelle douce',
    bgStart: '#F7F2E8',
    bgEnd: '#E6EFEF',
    accent: '#0F5F6D',
    secondary: '#C58C3B',
  },
  {
    id: 'CLEAN_EDITORIAL',
    label: 'Éditorial clair',
    bgStart: '#FAF8F5',
    bgEnd: '#EBE4D7',
    accent: '#1F4E5F',
    secondary: '#B45309',
  },
  {
    id: 'MINIMAL_DIAGRAM',
    label: 'Schéma épuré',
    bgStart: '#F2F6F7',
    bgEnd: '#DCE8EB',
    accent: '#0D4D58',
    secondary: '#3E7C87',
  },
  {
    id: 'WARM_NATURAL',
    label: 'Lumière naturelle',
    bgStart: '#FBF5EB',
    bgEnd: '#ECDAC0',
    accent: '#7C4A1E',
    secondary: '#2B6E73',
  },
];

export interface AiIllustrationResult {
  ok: boolean;
  dataUrl?: string;
  error?: string;
  isPlaceholder: boolean;
}

/**
 * Interface unique de génération d'illustration (version aperçu exemple hors-ligne,
 * fidèle à PlaceholderAiIllustrationRepository.kt côté Android).
 */
export async function generatePlaceholderIllustration(
  prompt: string,
  style: IllustrationStyle,
  contextTitle = ''
): Promise<AiIllustrationResult> {
  const cleanPrompt = prompt.trim();
  if (!cleanPrompt) {
    return {
      ok: false,
      error: "Veuillez décrire l'illustration souhaitée.",
      isPlaceholder: true,
    };
  }

  await new Promise((r) => window.setTimeout(r, 380));

  const width = 1024;
  const height = 640;
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    return {
      ok: false,
      error: 'Impossible de créer le canevas d’aperçu.',
      isPlaceholder: true,
    };
  }

  const grad = ctx.createLinearGradient(0, 0, width, height);
  grad.addColorStop(0, style.bgStart);
  grad.addColorStop(1, style.bgEnd);
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, width, height);

  ctx.save();
  ctx.globalAlpha = 0.1;
  ctx.fillStyle = style.accent;
  ctx.beginPath();
  ctx.arc(width * 0.86, height * 0.24, 190, 0, Math.PI * 2);
  ctx.fill();

  ctx.globalAlpha = 0.12;
  ctx.fillStyle = style.secondary;
  ctx.beginPath();
  ctx.arc(width * 0.14, height * 0.86, 210, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();

  // Inner card
  roundRect(ctx, 48, 48, width - 96, height - 96, 36);
  ctx.fillStyle = 'rgba(255,255,255,0.9)';
  ctx.fill();
  ctx.lineWidth = 3;
  ctx.strokeStyle = style.accent + '55';
  ctx.stroke();

  // Honest disclosure pill
  roundRect(ctx, 88, 84, 540, 56, 28);
  ctx.fillStyle = '#FEF3C7';
  ctx.fill();
  ctx.lineWidth = 2;
  ctx.strokeStyle = '#D97706';
  ctx.stroke();

  ctx.fillStyle = '#92400E';
  ctx.font = 'bold 22px system-ui, -apple-system, sans-serif';
  ctx.fillText('APERÇU EXEMPLE  •  FIREBASE REQUIS', 114, 120);

  ctx.fillStyle = style.accent;
  ctx.font = 'bold 22px system-ui, -apple-system, sans-serif';
  ctx.textAlign = 'right';
  ctx.fillText(style.label, width - 88, 120);
  ctx.textAlign = 'left';

  // Wrapped prompt text
  ctx.fillStyle = '#1F2933';
  ctx.font = 'bold 38px system-ui, -apple-system, sans-serif';
  const clipped = cleanPrompt.length > 150 ? cleanPrompt.slice(0, 147) + '…' : cleanPrompt;
  drawWrappedText(ctx, clipped, 88, 218, width - 176, 52, 4);

  if (contextTitle.trim()) {
    ctx.fillStyle = style.accent;
    ctx.font = '25px system-ui, -apple-system, sans-serif';
    const ctxText =
      contextTitle.length > 64 ? contextTitle.slice(0, 61) + '…' : contextTitle;
    ctx.fillText(`Sujet : ${ctxText}`, 88, height - 154);
  }

  ctx.strokeStyle = style.accent + '3D';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(88, height - 122);
  ctx.lineTo(width - 88, height - 122);
  ctx.stroke();

  ctx.fillStyle = '#52606D';
  ctx.font = '22px system-ui, -apple-system, sans-serif';
  ctx.fillText(
    "Illustration générée à titre d'exemple. Activez Firebase pour la génération Gemini.",
    88,
    height - 82
  );

  return {
    ok: true,
    dataUrl: canvas.toDataURL('image/png'),
    isPlaceholder: true,
  };
}

function roundRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number
) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.lineTo(x + w - r, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + r);
  ctx.lineTo(x + w, y + h - r);
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
  ctx.lineTo(x + r, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - r);
  ctx.lineTo(x, y + r);
  ctx.quadraticCurveTo(x, y, x + r, y);
  ctx.closePath();
}

function drawWrappedText(
  ctx: CanvasRenderingContext2D,
  text: string,
  x: number,
  y: number,
  maxWidth: number,
  lineHeight: number,
  maxLines: number
) {
  const words = text.split(/\s+/);
  let line = '';
  let lineCount = 0;

  for (let i = 0; i < words.length; i++) {
    const testLine = line ? `${line} ${words[i]}` : words[i];
    if (ctx.measureText(testLine).width > maxWidth && line) {
      ctx.fillText(line, x, y + lineCount * lineHeight);
      line = words[i];
      lineCount++;
      if (lineCount >= maxLines - 1) {
        const rest = [line, ...words.slice(i + 1)].join(' ');
        const finalLine = rest.length > 42 ? rest.slice(0, 39) + '…' : rest;
        ctx.fillText(finalLine, x, y + lineCount * lineHeight);
        return;
      }
    } else {
      line = testLine;
    }
  }
  if (line && lineCount < maxLines) {
    ctx.fillText(line, x, y + lineCount * lineHeight);
  }
}
