import { DEFAULT_GEMINI_IMAGE_MODEL } from './storage';

export type IllustrationStyleId =
  | 'SOFT_WATERCOLOR'
  | 'CLEAN_EDITORIAL'
  | 'MINIMAL_DIAGRAM'
  | 'WARM_NATURAL';

export interface IllustrationStyle {
  id: IllustrationStyleId;
  label: string;
  promptHint: string;
}

export const ILLUSTRATION_STYLES: IllustrationStyle[] = [
  {
    id: 'SOFT_WATERCOLOR',
    label: 'Aquarelle douce',
    promptHint:
      'aquarelle douce, tons pastel chauds et apaisants, texture papier délicate, composition épurée et lisible, sans texte',
  },
  {
    id: 'CLEAN_EDITORIAL',
    label: 'Éditorial clair',
    promptHint:
      'illustration éditoriale moderne et nette, aplats harmonieux, contraste doux, esthétique soignée et respectueuse, sans texte',
  },
  {
    id: 'MINIMAL_DIAGRAM',
    label: 'Schéma épuré',
    promptHint:
      'illustration vectorielle minimaliste, formes géométriques simples, palette sobre bleu-canard et ocre, arrière-plan clair, sans texte',
  },
  {
    id: 'WARM_NATURAL',
    label: 'Lumière naturelle',
    promptHint:
      'scène illustrée réaliste et chaleureuse baignée de lumière naturelle dorée, ambiance sereine et digne, sans texte',
  },
];

export interface GeminiImageModelOption {
  id: string;
  label: string;
}

export const GEMINI_IMAGE_MODELS: GeminiImageModelOption[] = [
  {
    id: 'gemini-2.5-flash-image',
    label: 'Gemini 2.5 Flash Image (rapide, recommandé)',
  },
  {
    id: 'gemini-3.1-flash-image-preview',
    label: 'Gemini 3.1 Flash Image Preview',
  },
  {
    id: 'gemini-3-pro-image-preview',
    label: 'Gemini 3 Pro Image Preview (haute qualité)',
  },
];

export interface AiIllustrationResult {
  ok: boolean;
  dataUrl?: string;
  error?: string;
  modelUsed?: string;
}

export interface GenerateIllustrationParams {
  apiKey: string;
  model?: string;
  prompt: string;
  style: IllustrationStyle;
  contextTitle?: string;
}

interface GeminiPart {
  text?: string;
  inlineData?: {
    mimeType?: string;
    data?: string;
  };
  inline_data?: {
    mime_type?: string;
    data?: string;
  };
}

interface GeminiResponsePayload {
  candidates?: Array<{
    content?: {
      parts?: GeminiPart[];
    };
    finishReason?: string;
  }>;
  promptFeedback?: {
    blockReason?: string;
  };
  error?: {
    code?: number;
    message?: string;
    status?: string;
  };
}

const REQUEST_TIMEOUT_MS = 60_000;

export function getGeminiModelLabel(modelId: string): string {
  return GEMINI_IMAGE_MODELS.find((m) => m.id === modelId)?.label ?? modelId;
}

export async function generateIllustrationWithGemini({
  apiKey,
  model = DEFAULT_GEMINI_IMAGE_MODEL,
  prompt,
  style,
  contextTitle = '',
}: GenerateIllustrationParams): Promise<AiIllustrationResult> {
  const cleanKey = apiKey.trim();
  if (!cleanKey) {
    return {
      ok: false,
      error:
        "Aucune clé API Gemini n'est enregistrée. Ajoutez-la dans les Paramètres pour générer une illustration.",
    };
  }

  const cleanPrompt = prompt.trim();
  if (!cleanPrompt) {
    return {
      ok: false,
      error: "Veuillez décrire l'illustration souhaitée.",
    };
  }

  const activeModel = model.trim() || DEFAULT_GEMINI_IMAGE_MODEL;
  const contextLine = contextTitle.trim()
    ? `Contexte du discours : ${contextTitle.trim()}.`
    : '';
  const composedPrompt = [
    `Crée une illustration de qualité professionnelle pour un exposé éducatif : ${cleanPrompt}.`,
    `Style visuel : ${style.promptHint}.`,
    contextLine,
    'Aucun texte, aucune légende, aucun filigrane ni logo dans l’image.',
  ]
    .filter(Boolean)
    .join(' ');

  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(
    activeModel
  )}:generateContent`;

  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  try {
    const response = await fetch(endpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'x-goog-api-key': cleanKey,
      },
      body: JSON.stringify({
        contents: [
          {
            parts: [{ text: composedPrompt }],
          },
        ],
        generationConfig: {
          responseModalities: ['TEXT', 'IMAGE'],
        },
      }),
      signal: controller.signal,
    });

    let payload: GeminiResponsePayload | null = null;
    try {
      payload = (await response.json()) as GeminiResponsePayload;
    } catch {
      payload = null;
    }

    if (!response.ok) {
      const apiMsg = payload?.error?.message?.trim();
      if (response.status === 400 && apiMsg?.toLowerCase().includes('api key')) {
        return {
          ok: false,
          error: 'Clé API Gemini invalide. Vérifiez-la dans les Paramètres.',
        };
      }
      if (response.status === 401 || response.status === 403) {
        return {
          ok: false,
          error:
            "Accès refusé par Gemini (clé invalide, restreinte ou facturation non activée pour la génération d'images).",
        };
      }
      if (response.status === 404) {
        return {
          ok: false,
          error: `Modèle « ${activeModel} » indisponible. Choisissez un autre modèle dans les Paramètres.`,
        };
      }
      if (response.status === 429) {
        return {
          ok: false,
          error: 'Quota Gemini dépassé ou trop de requêtes. Patientez un instant puis réessayez.',
        };
      }
      return {
        ok: false,
        error: apiMsg
          ? `Erreur Gemini (${response.status}) : ${apiMsg}`
          : `Erreur lors de l'appel Gemini (code HTTP ${response.status}).`,
      };
    }

    const blockReason = payload?.promptFeedback?.blockReason;
    if (blockReason) {
      return {
        ok: false,
        error: `La demande a été bloquée par le filtre de sécurité (${blockReason}). Reformulez votre description.`,
      };
    }

    const candidate = payload?.candidates?.[0];
    const parts = candidate?.content?.parts ?? [];

    for (const part of parts) {
      const inline = part.inlineData ?? part.inline_data;
      const mimeType =
        (part.inlineData?.mimeType ?? part.inline_data?.mime_type ?? 'image/png').trim() ||
        'image/png';
      if (inline?.data) {
        return {
          ok: true,
          dataUrl: `data:${mimeType};base64,${inline.data}`,
          modelUsed: activeModel,
        };
      }
    }

    const textOnly = parts
      .map((p) => p.text?.trim() ?? '')
      .filter(Boolean)
      .join(' ');
    if (textOnly) {
      return {
        ok: false,
        error: `Gemini n'a pas renvoyé d'image : ${textOnly.slice(0, 220)}`,
      };
    }

    return {
      ok: false,
      error: candidate?.finishReason
        ? `Aucune image générée (motif : ${candidate.finishReason}).`
        : "Aucune image n'a été retournée par Gemini.",
    };
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') {
      return {
        ok: false,
        error: 'Délai dépassé (60 s). Vérifiez votre connexion ou réessayez.',
      };
    }
    return {
      ok: false,
      error:
        "Impossible de joindre l'API Gemini. Vérifiez votre connexion Internet et votre clé API.",
    };
  } finally {
    window.clearTimeout(timeoutId);
  }
}
