import React from 'react';
import { BookOpen, ExternalLink, X, FileText } from 'lucide-react';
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

interface StudyReaderPanelProps {
  target: StudyReaderTarget;
  textScale?: number;
  onClose: () => void;
  asModal?: boolean;
}

export const StudyReaderPanel: React.FC<StudyReaderPanelProps> = ({
  target,
  textScale = 1,
  onClose,
  asModal = false,
}) => {
  const refLabel = target.reference.trim();
  const isBible = refLabel ? isBibleReference(refLabel) : true;
  const jwUrl = refLabel ? buildJwStudyBibleUrl(refLabel) : JW_ORG_FR_HOME;
  const wolUrl = refLabel ? buildWolStudyBibleUrl(refLabel) : WOL_FR_HOME;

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
          <BookOpen size={20} style={{ color: 'var(--node-read)', flexShrink: 0 }} />
          <div style={{ minWidth: 0 }}>
            <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 800 }}>
              {refLabel || 'Bible d’étude & Références officielles'}
            </h3>
            <p style={{ margin: '2px 0 0', fontSize: '0.75rem', color: 'var(--text-muted)' }}>
              {isBible
                ? JW_STUDY_BIBLE_EDITION_LABEL
                : 'Sources officielles : jw.org/fr & wol.jw.org/fr'}
            </p>
          </div>
        </div>
        <button className="icon-btn" onClick={onClose} aria-label="Fermer le lecteur">
          <X size={18} />
        </button>
      </div>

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

      <div className="notice-box">
        <div>
          Sur navigateur web, <strong>jw.org</strong> et <strong>wol.jw.org</strong> bloquent
          l’intégration directe en cadre (sécurité du navigateur). Utilisez les boutons ci-dessous
          pour ouvrir la référence exacte sur les sites officiels.
        </div>
      </div>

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
