import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  BookOpen,
  ClipboardPaste,
  ExternalLink,
  FileText,
  Image as ImageIcon,
  ImagePlus,
  RefreshCw,
  Trash2,
  X,
} from 'lucide-react';
import { StudyReaderTarget } from '../types/speech';
import {
  JW_ORG_FR_HOME,
  JW_STUDY_BIBLE_EDITION_LABEL,
  WOL_FR_HOME,
  buildJwStudyBibleUrl,
  buildWolStudyBibleUrl,
  isBibleReference,
  openOfficialUrl,
} from '../utils/jwOrgHelper';
import { compressImageFileToDataUrl } from '../utils/storage';

interface StudyReaderPanelProps {
  target: StudyReaderTarget;
  textScale?: number;
  onClose: () => void;
  onSaveLocalImage?: (dataUrl: string) => Promise<void> | void;
  onRemoveLocalImage?: () => Promise<void> | void;
  asModal?: boolean;
}

const MEDIA_REF_REGEX =
  /\b(image|illustration|photo|visuel|diapo|sch[ée]ma|tableau|m[ée]dia|appel\s+final)\b/i;

export const StudyReaderPanel: React.FC<StudyReaderPanelProps> = ({
  target,
  textScale = 1,
  onClose,
  onSaveLocalImage,
  onRemoveLocalImage,
  asModal = false,
}) => {
  const refLabel = target.reference.trim();
  const isMediaTarget =
    target.nodeType === 'MEDIA' || (refLabel.length > 0 && MEDIA_REF_REGEX.test(refLabel));
  const isBible = !isMediaTarget && (refLabel ? isBibleReference(refLabel) : true);
  const jwUrl = refLabel ? buildJwStudyBibleUrl(refLabel) : JW_ORG_FR_HOME;
  const wolUrl = refLabel ? buildWolStudyBibleUrl(refLabel) : WOL_FR_HOME;

  const canManageImage = isMediaTarget && Boolean(onSaveLocalImage);
  const currentImage = target.imagePath?.trim() || '';

  const fileInputRef = useRef<HTMLInputElement>(null);
  const [isSaving, setIsSaving] = useState(false);
  const [isDragOver, setIsDragOver] = useState(false);
  const [imageStatus, setImageStatus] = useState<string | null>(null);
  const [imageError, setImageError] = useState<string | null>(null);

  useEffect(() => {
    setImageStatus(null);
    setImageError(null);
  }, [target.nodeId, target.reference]);

  const handleImportFile = useCallback(
    async (file: File) => {
      if (!onSaveLocalImage) return;
      if (!file.type.startsWith('image/')) {
        setImageError('Veuillez sélectionner ou coller un fichier image valide.');
        return;
      }
      setIsSaving(true);
      setImageError(null);
      setImageStatus(null);
      try {
        const dataUrl = await compressImageFileToDataUrl(file, 1280);
        await onSaveLocalImage(dataUrl);
        setImageStatus('Image enregistrée localement (disponible hors ligne).');
      } catch {
        setImageError("Impossible d'importer cette image.");
      } finally {
        setIsSaving(false);
      }
    },
    [onSaveLocalImage]
  );

  // Collage direct Ctrl+V / Cmd+V depuis le presse-papiers
  useEffect(() => {
    if (!canManageImage) return;
    const onPaste = (e: ClipboardEvent) => {
      const items = e.clipboardData?.items;
      if (!items) return;
      for (let i = 0; i < items.length; i++) {
        const item = items[i];
        if (item.type.startsWith('image/')) {
          const blob = item.getAsFile();
          if (blob) {
            e.preventDefault();
            void handleImportFile(blob);
            return;
          }
        }
      }
    };
    window.addEventListener('paste', onPaste);
    return () => window.removeEventListener('paste', onPaste);
  }, [canManageImage, handleImportFile]);

  const handleRemove = async () => {
    if (!onRemoveLocalImage) return;
    setIsSaving(true);
    setImageError(null);
    setImageStatus(null);
    try {
      await onRemoveLocalImage();
      setImageStatus('Image supprimée.');
    } catch {
      setImageError("Impossible de supprimer l'image.");
    } finally {
      setIsSaving(false);
    }
  };

  const content = (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        height: asModal ? 'auto' : '100%',
        gap: 14,
        padding: asModal ? 0 : 18,
      }}
    >
      <div
        style={{
          display: 'flex',
          alignItems: 'flex-start',
          justifyContent: 'space-between',
          gap: 10,
          borderBottom: '1px solid var(--outline-soft)',
          paddingBottom: 12,
        }}
      >
        <div style={{ display: 'flex', gap: 10, alignItems: 'center', minWidth: 0 }}>
          {isMediaTarget ? (
            <ImageIcon size={20} style={{ color: 'var(--node-media)', flexShrink: 0 }} />
          ) : (
            <BookOpen size={20} style={{ color: 'var(--node-read)', flexShrink: 0 }} />
          )}
          <div style={{ minWidth: 0 }}>
            <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 800 }}>
              {refLabel || 'Bible d’étude & Références officielles'}
            </h3>
            <p style={{ margin: '2px 0 0', fontSize: '0.75rem', color: 'var(--text-muted)' }}>
              {isMediaTarget
                ? 'Illustration locale hors ligne · jw.org/fr & wol.jw.org/fr'
                : isBible
                  ? JW_STUDY_BIBLE_EDITION_LABEL
                  : 'Sources officielles : jw.org/fr & wol.jw.org/fr'}
            </p>
          </div>
        </div>
        <button className="icon-btn" onClick={onClose} aria-label="Fermer le lecteur">
          <X size={18} />
        </button>
      </div>

      {/* Section Image / Illustration locale avec import fichier, Ctrl+V et glisser-déposer */}
      {isMediaTarget && (
        <div
          onDragOver={(e) => {
            if (!canManageImage) return;
            e.preventDefault();
            setIsDragOver(true);
          }}
          onDragLeave={() => setIsDragOver(false)}
          onDrop={(e) => {
            if (!canManageImage) return;
            e.preventDefault();
            setIsDragOver(false);
            const dropped = e.dataTransfer.files?.[0];
            if (dropped) void handleImportFile(dropped);
          }}
          style={{
            background: isDragOver ? 'var(--primary-container)' : 'var(--surface-variant)',
            border: isDragOver
              ? '2px dashed var(--primary)'
              : '1px solid var(--outline-soft)',
            borderRadius: 16,
            padding: 12,
            display: 'flex',
            flexDirection: 'column',
            gap: 10,
            transition: 'background 0.15s ease, border-color 0.15s ease',
          }}
        >
          {currentImage ? (
            <>
              <div
                style={{
                  borderRadius: 12,
                  overflow: 'hidden',
                  border: '1px solid var(--outline-soft)',
                  background: 'var(--surface)',
                }}
              >
                <img
                  src={currentImage}
                  alt={refLabel || 'Illustration locale'}
                  style={{
                    width: '100%',
                    maxHeight: 320,
                    objectFit: 'contain',
                    display: 'block',
                  }}
                />
              </div>

              {canManageImage && (
                <div
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: 8,
                    flexWrap: 'wrap',
                  }}
                >
                  <span style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
                    Ctrl+V pour remplacer rapidement
                  </span>
                  <div style={{ display: 'flex', gap: 6 }}>
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      disabled={isSaving}
                      onClick={() => fileInputRef.current?.click()}
                    >
                      <RefreshCw size={13} /> Remplacer
                    </button>
                    {onRemoveLocalImage && (
                      <button
                        type="button"
                        className="btn btn-danger btn-sm"
                        disabled={isSaving}
                        onClick={() => void handleRemove()}
                      >
                        <Trash2 size={13} /> Supprimer
                      </button>
                    )}
                  </div>
                </div>
              )}
            </>
          ) : canManageImage ? (
            <div
              style={{
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                textAlign: 'center',
                gap: 10,
                padding: '16px 12px',
              }}
            >
              <div
                style={{
                  width: 44,
                  height: 44,
                  borderRadius: '50%',
                  background: 'var(--primary-container)',
                  color: 'var(--primary)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                <ImagePlus size={22} />
              </div>
              <div style={{ fontSize: '0.84rem', color: 'var(--text-muted)', lineHeight: 1.4 }}>
                Importez ou collez votre visuel pour l’afficher instantanément hors ligne au pupitre.
              </div>
              <button
                type="button"
                className="btn btn-primary"
                disabled={isSaving}
                onClick={() => fileInputRef.current?.click()}
                style={{ width: '100%' }}
              >
                <ImagePlus size={16} />
                {isSaving ? 'Enregistrement…' : 'Importer une image locale'}
              </button>
              <div
                style={{
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: 6,
                  fontSize: '0.74rem',
                  color: 'var(--text-muted)',
                }}
              >
                <ClipboardPaste size={13} /> Ou collez une image directement (Ctrl+V)
              </div>
            </div>
          ) : null}

          <input
            ref={fileInputRef}
            type="file"
            accept="image/*"
            hidden
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) void handleImportFile(file);
              e.target.value = '';
            }}
          />

          {imageStatus && (
            <div style={{ fontSize: '0.75rem', color: 'var(--ok)', fontWeight: 600 }}>
              {imageStatus}
            </div>
          )}
          {imageError && (
            <div style={{ fontSize: '0.75rem', color: 'var(--danger)', fontWeight: 600 }}>
              {imageError}
            </div>
          )}
        </div>
      )}

      {target.localVerseText && (
        <div
          style={{
            background: 'var(--surface-variant)',
            border: '1px solid var(--outline-soft)',
            borderLeft: '4px solid var(--node-read)',
            borderRadius: 14,
            padding: 16,
          }}
        >
          <p
            style={{
              margin: 0,
              fontSize: `${Math.round(18 * textScale)}px`,
              lineHeight: 1.55,
              fontWeight: 500,
            }}
          >
            « {target.localVerseText} »
          </p>
          <p style={{ margin: '10px 0 0', fontSize: '0.74rem', color: 'var(--text-muted)' }}>
            {JW_STUDY_BIBLE_EDITION_LABEL}
          </p>
        </div>
      )}

      {target.noteText && (
        <div
          style={{
            display: 'flex',
            gap: 8,
            alignItems: 'flex-start',
            fontSize: '0.88rem',
            color: 'var(--text-muted)',
            background: 'var(--surface)',
            border: '1px solid var(--outline-soft)',
            borderRadius: 12,
            padding: 12,
          }}
        >
          <FileText size={16} style={{ flexShrink: 0, marginTop: 2 }} />
          <span>{target.noteText}</span>
        </div>
      )}

      {/* Encadré jaune affiché seulement si aucune image locale n'occupe déjà la place */}
      {!(isMediaTarget && currentImage) && (
        <div className="notice-box">
          <div>
            Sur navigateur web, <strong>jw.org</strong> et <strong>wol.jw.org</strong> bloquent
            l’intégration directe en cadre (sécurité du navigateur). Utilisez les boutons ci-dessous
            pour ouvrir la référence exacte sur les sites officiels.
          </div>
        </div>
      )}

      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <button
          className="btn btn-primary"
          onClick={() => openOfficialUrl(jwUrl)}
          style={{ justifyContent: 'space-between', minHeight: 46 }}
        >
          <span>{isBible ? "Ouvrir l'édition d'étude (jw.org/fr)" : 'Rechercher sur jw.org/fr'}</span>
          <ExternalLink size={16} />
        </button>

        <button
          className="btn btn-outline"
          onClick={() => openOfficialUrl(wolUrl)}
          style={{ justifyContent: 'space-between', minHeight: 46 }}
        >
          <span>{isBible ? 'Ouvrir dans wol.jw.org/fr (nwtsty)' : 'Rechercher sur wol.jw.org/fr'}</span>
          <ExternalLink size={16} />
        </button>
      </div>

      <div
        style={{
          fontSize: '0.72rem',
          color: 'var(--text-muted)',
          wordBreak: 'break-all',
          marginTop: 'auto',
          paddingTop: 10,
          borderTop: '1px solid var(--outline-soft)',
        }}
      >
        <div>Lien vérifié jw.org : {jwUrl}</div>
        <div style={{ marginTop: 4 }}>Lien vérifié wol.jw.org : {wolUrl}</div>
      </div>
    </div>
  );

  if (!asModal) {
    return content;
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
        {content}
      </div>
    </div>
  );
};
