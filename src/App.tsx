import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  BookOpen,
  GitFork,
  Library,
  Moon,
  PlayCircle,
  Settings,
  Sun,
} from 'lucide-react';
import {
  AppTab,
  SpeechBranch,
  SpeechTalk,
  StudyReaderTarget,
  TimerState,
  getTotalDurationMinutes,
  rescaleBranchesToTarget,
  uid,
} from './types/speech';
import {
  downloadTextFile,
  exportLibraryJson,
  loadDarkMode,
  loadTalks,
  parseLibraryJson,
  saveDarkMode,
  saveTalks,
} from './utils/storage';
import {
  buildNodeImageKey,
  deleteNodeImage,
  getAllNodeImages,
  saveNodeImage,
} from './utils/imageDb';
import { LibraryView } from './components/LibraryView';
import { MindMapView } from './components/MindMapView';
import { PupitreView } from './components/PupitreView';
import { ImportOutlineModal, SettingsModal, TalkMetaModal } from './components/Modals';
import { StudyReaderPanel } from './components/StudyReaderPanel';

const INITIAL_TIMER: TimerState = {
  isRunning: false,
  isCountdown: true,
  elapsedTotalSeconds: 0,
  focusedBranchId: null,
  branchElapsedSeconds: {},
  textScale: 1,
};

export function App() {
  const [talks, setTalks] = useState<SpeechTalk[]>(() => loadTalks());
  const [activeTalkId, setActiveTalkId] = useState<string | null>(() => {
    const initial = loadTalks();
    return initial[0]?.id ?? null;
  });
  const [tab, setTab] = useState<AppTab>('LIBRARY');
  const [searchQuery, setSearchQuery] = useState('');
  const [isDark, setIsDark] = useState<boolean>(() => loadDarkMode());
  const [timer, setTimer] = useState<TimerState>(INITIAL_TIMER);
  const [toast, setToast] = useState<string | null>(null);

  const [showCreateModal, setShowCreateModal] = useState(false);
  const [editingMetaTalk, setEditingMetaTalk] = useState<SpeechTalk | null>(null);
  const [showImportOutlineModal, setShowImportOutlineModal] = useState(false);
  const [showSettingsModal, setShowSettingsModal] = useState(false);
  const [settingsVersion, setSettingsVersion] = useState(0);
  const [portalReader, setPortalReader] = useState<StudyReaderTarget | null>(null);
  const [printTalk, setPrintTalk] = useState<SpeechTalk | null>(null);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
  }, []);

  useEffect(() => {
    if (!toast) return;
    const t = window.setTimeout(() => setToast(null), 2800);
    return () => window.clearTimeout(t);
  }, [toast]);

  useEffect(() => {
    saveTalks(talks);
  }, [talks]);

  // Hydrate offline Base64 images saved in IndexedDB on startup
  useEffect(() => {
    let cancelled = false;
    getAllNodeImages()
      .then((imageMap) => {
        if (cancelled) return;
        const keys = Object.keys(imageMap);
        if (keys.length === 0) return;
        setTalks((prev) =>
          prev.map((talk) => {
            let talkChanged = false;
            const nextBranches = talk.branches.map((branch) => {
              let branchChanged = false;
              const nextNodes = branch.subNodes.map((node) => {
                const stored = imageMap[buildNodeImageKey(talk.id, node.id)];
                if (stored && stored !== node.imagePath) {
                  branchChanged = true;
                  talkChanged = true;
                  return { ...node, imagePath: stored };
                }
                return node;
              });
              return branchChanged ? { ...branch, subNodes: nextNodes } : branch;
            });
            return talkChanged ? { ...talk, branches: nextBranches } : talk;
          })
        );
      })
      .catch(() => {
        // IndexedDB indisponible : repli automatique sur localStorage
      });
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    saveDarkMode(isDark);
    document.documentElement.setAttribute('data-theme', isDark ? 'dark' : 'light');
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute('content', isDark ? '#0F1419' : '#0F5F6D');
    }
  }, [isDark]);

  // Dual Timer ticking loop
  useEffect(() => {
    if (!timer.isRunning) return;
    const interval = window.setInterval(() => {
      setTimer((prev) => {
        const nextBranchMap = { ...prev.branchElapsedSeconds };
        if (prev.focusedBranchId) {
          nextBranchMap[prev.focusedBranchId] = (nextBranchMap[prev.focusedBranchId] ?? 0) + 1;
        }
        return {
          ...prev,
          elapsedTotalSeconds: prev.elapsedTotalSeconds + 1,
          branchElapsedSeconds: nextBranchMap,
        };
      });
    }, 1000);
    return () => window.clearInterval(interval);
  }, [timer.isRunning]);

  const activeTalk = useMemo(
    () => talks.find((t) => t.id === activeTalkId) ?? talks[0] ?? null,
    [talks, activeTalkId]
  );

  const filteredTalks = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return talks;
    return talks.filter(
      (t) =>
        t.title.toLowerCase().includes(q) ||
        t.talkNumber.toLowerCase().includes(q) ||
        t.objective.toLowerCase().includes(q)
    );
  }, [talks, searchQuery]);

  const mutateActiveTalk = (updater: (talk: SpeechTalk) => SpeechTalk) => {
    if (!activeTalk) return;
    setTalks((prev) =>
      prev.map((t) =>
        t.id === activeTalk.id ? { ...updater(t), updatedAt: Date.now() } : t
      )
    );
  };

  const openInPupitre = (talk: SpeechTalk) => {
    setActiveTalkId(talk.id);
    setTimer((prev) => ({
      ...prev,
      focusedBranchId: prev.focusedBranchId ?? talk.branches[0]?.id ?? null,
    }));
    setTab('PUPITRE');
  };

  const handleSaveMeta = (
    targetId: string | null,
    data: {
      talkNumber: string;
      title: string;
      objective: string;
      targetDurationMinutes: number;
      rescaleBranches: boolean;
      initialBranches?: SpeechBranch[];
    }
  ) => {
    if (!targetId) {
      const created: SpeechTalk = {
        id: uid(),
        talkNumber: data.talkNumber,
        title: data.title,
        objective: data.objective,
        targetDurationMinutes: data.targetDurationMinutes,
        updatedAt: Date.now(),
        branches: data.initialBranches ?? [],
      };
      setTalks((prev) => [created, ...prev]);
      setActiveTalkId(created.id);
      setShowCreateModal(false);
      setTab('MINDMAP');
      showToast('Nouveau plan créé');
      return;
    }

    setTalks((prev) =>
      prev.map((t) => {
        if (t.id !== targetId) return t;
        const nextBranches =
          data.rescaleBranches && t.branches.length > 0
            ? rescaleBranchesToTarget(t.branches, data.targetDurationMinutes)
            : t.branches;
        return {
          ...t,
          talkNumber: data.talkNumber,
          title: data.title,
          objective: data.objective,
          targetDurationMinutes: data.targetDurationMinutes,
          branches: nextBranches,
          updatedAt: Date.now(),
        };
      })
    );
    setEditingMetaTalk(null);
    showToast('Sujet et durée mis à jour');
  };

  const handlePrintPdf = (talk: SpeechTalk) => {
    setPrintTalk(talk);
    window.setTimeout(() => {
      window.print();
    }, 80);
  };

  if (tab === 'PUPITRE') {
    return (
      <>
        <PupitreView
          talk={activeTalk}
          timer={timer}
          isDark={isDark}
          onToggleDark={() => setIsDark((d) => !d)}
          onExit={() => setTab('MINDMAP')}
          onToggleRun={() =>
            setTimer((prev) => ({
              ...prev,
              isRunning: !prev.isRunning,
              focusedBranchId: prev.focusedBranchId ?? activeTalk?.branches[0]?.id ?? null,
            }))
          }
          onReset={() =>
            setTimer((prev) => ({
              ...INITIAL_TIMER,
              isCountdown: prev.isCountdown,
              textScale: prev.textScale,
              focusedBranchId: activeTalk?.branches[0]?.id ?? null,
            }))
          }
          onToggleCountdown={() =>
            setTimer((prev) => ({ ...prev, isCountdown: !prev.isCountdown }))
          }
          onFocusBranch={(branchId) =>
            setTimer((prev) => ({ ...prev, focusedBranchId: branchId }))
          }
          onAdjustScale={(delta) =>
            setTimer((prev) => ({
              ...prev,
              textScale: Math.max(0.8, Math.min(1.6, Number((prev.textScale + delta).toFixed(2)))),
            }))
          }
          onUpdateNodeImage={async (branchId, nodeId, dataUrl) => {
            if (!activeTalk) return;
            const key = buildNodeImageKey(activeTalk.id, nodeId);
            try {
              if (dataUrl) {
                await saveNodeImage(key, dataUrl);
              } else {
                await deleteNodeImage(key);
              }
            } catch {
              // Continuer avec le state React / localStorage si IndexedDB échoue
            }
            mutateActiveTalk((t) => ({
              ...t,
              branches: t.branches.map((b) =>
                b.id === branchId
                  ? {
                      ...b,
                      subNodes: b.subNodes.map((n) =>
                        n.id === nodeId ? { ...n, imagePath: dataUrl } : n
                      ),
                    }
                  : b
              ),
            }));
            showToast(dataUrl ? 'Image enregistrée hors ligne' : 'Image supprimée');
          }}
        />
        {toast && <div className="toast">{toast}</div>}
      </>
    );
  }

  return (
    <>
      <div className="app-shell">
        {/* Desktop Persistent Sidebar (>= 1100px) */}
        <aside className="desktop-sidebar">
          <div className="sidebar-brand">
            <h1>Fil d'Orateur</h1>
            <p>OrateurMind · Édition Web & PWA</p>
          </div>
          <div className="divider" />

          <div className="sidebar-scroll">
            <button
              className={`nav-item ${tab === 'LIBRARY' ? 'active' : ''}`}
              onClick={() => setTab('LIBRARY')}
            >
              <Library size={18} /> Bibliothèque
            </button>
            <button
              className={`nav-item ${tab === 'MINDMAP' ? 'active' : ''}`}
              onClick={() => setTab('MINDMAP')}
            >
              <GitFork size={18} /> Carte Mentale
            </button>
            <button
              className="nav-item"
              onClick={() => {
                if (activeTalk) openInPupitre(activeTalk);
                else showToast("Créez ou importez d'abord un plan.");
              }}
            >
              <PlayCircle size={18} /> Mode Pupitre
            </button>

            <div className="divider" />
            <div className="section-label">Sources officielles</div>

            <button
              className="btn btn-outline btn-sm"
              style={{ width: '100%', justifyContent: 'flex-start' }}
              onClick={() =>
                setPortalReader({ reference: '', initialSource: 'JW_STUDY_BIBLE' })
              }
            >
              <BookOpen size={15} /> Bible d'étude (jw.org)
            </button>
            <button
              className="btn btn-outline btn-sm"
              style={{ width: '100%', justifyContent: 'flex-start' }}
              onClick={() =>
                setPortalReader({ reference: '', initialSource: 'WOL_LIBRARY' })
              }
            >
              <BookOpen size={15} /> wol.jw.org/fr
            </button>
          </div>

          <button
            className="btn btn-outline btn-sm"
            style={{ width: '100%' }}
            onClick={() => setShowSettingsModal(true)}
          >
            <Settings size={15} /> Paramètres (IA Gemini)
          </button>

          <button
            className="btn btn-outline btn-sm"
            style={{ width: '100%' }}
            onClick={() => setIsDark((d) => !d)}
          >
            {isDark ? <Sun size={15} /> : <Moon size={15} />}
            {isDark ? 'Passer en thème clair' : 'Passer en thème sombre'}
          </button>

          <div className="shortcut-box">
            <strong>Raccourcis PC</strong>
            Molette : Zoom carte<br />
            +/− / 0 : Zoom / Centrer<br />
            Espace : Chrono Pupitre
          </div>
        </aside>

        {/* Tablet Navigation Rail (640px - 1099px) */}
        <nav className="nav-rail" aria-label="Navigation principale">
          <button
            className={`rail-item ${tab === 'LIBRARY' ? 'active' : ''}`}
            onClick={() => setTab('LIBRARY')}
          >
            <Library size={20} />
            <span>Biblio</span>
          </button>
          <button
            className={`rail-item ${tab === 'MINDMAP' ? 'active' : ''}`}
            onClick={() => setTab('MINDMAP')}
          >
            <GitFork size={20} />
            <span>Carte</span>
          </button>
          <button
            className="rail-item"
            onClick={() => {
              if (activeTalk) openInPupitre(activeTalk);
              else showToast("Créez ou importez d'abord un plan.");
            }}
          >
            <PlayCircle size={20} />
            <span>Pupitre</span>
          </button>
          <button
            className="rail-item"
            style={{ marginTop: 'auto' }}
            onClick={() => setShowSettingsModal(true)}
            aria-label="Paramètres IA Gemini"
            title="Paramètres"
          >
            <Settings size={19} />
            <span>Réglages</span>
          </button>
          <button
            className="rail-item"
            onClick={() => setIsDark((d) => !d)}
            aria-label="Basculer thème"
          >
            {isDark ? <Sun size={19} /> : <Moon size={19} />}
          </button>
        </nav>

        {/* Main Content */}
        <main className="main-area">
          {tab === 'LIBRARY' ? (
            <LibraryView
              talks={filteredTalks}
              searchQuery={searchQuery}
              activeTalkId={activeTalk?.id ?? null}
              isDark={isDark}
              onToggleDark={() => setIsDark((d) => !d)}
              onOpenSettings={() => setShowSettingsModal(true)}
              onSearchChange={setSearchQuery}
              onOpenMindMap={(talk) => {
                setActiveTalkId(talk.id);
                setTab('MINDMAP');
              }}
              onOpenPupitre={openInPupitre}
              onCreateClick={() => setShowCreateModal(true)}
              onEditMeta={(talk) => setEditingMetaTalk(talk)}
              onImportOutlineClick={() => setShowImportOutlineModal(true)}
              onDuplicate={(talkId) => {
                const src = talks.find((t) => t.id === talkId);
                if (!src) return;
                const copy: SpeechTalk = {
                  ...structuredClone(src),
                  id: uid(),
                  title: `${src.title} (copie)`,
                  updatedAt: Date.now(),
                };
                setTalks((prev) => [copy, ...prev]);
                showToast('Discours dupliqué');
              }}
              onDelete={(talkId) => {
                setTalks((prev) => prev.filter((t) => t.id !== talkId));
                if (activeTalkId === talkId) setActiveTalkId(null);
                showToast('Discours supprimé');
              }}
              onExportJson={() => {
                downloadTextFile(
                  'FilDorateur_bibliotheque.json',
                  exportLibraryJson(talks),
                  'application/json'
                );
                showToast('Bibliothèque exportée en JSON');
              }}
              onImportJsonFile={async (file) => {
                try {
                  const text = await file.text();
                  const imported = parseLibraryJson(text);
                  if (imported.length === 0) {
                    showToast('Aucun discours dans le fichier');
                    return;
                  }
                  const normalized = imported.map((t) => ({
                    ...t,
                    id: uid(),
                    updatedAt: Date.now(),
                  }));
                  setTalks((prev) => [...normalized, ...prev]);
                  showToast(`${normalized.length} discours importé(s)`);
                } catch {
                  showToast('Fichier JSON invalide');
                }
              }}
              onPrintPdf={handlePrintPdf}
            />
          ) : (
            <MindMapView
              talk={activeTalk}
              isDark={isDark}
              onToggleDark={() => setIsDark((d) => !d)}
              onOpenSettings={() => setShowSettingsModal(true)}
              settingsVersion={settingsVersion}
              onOpenPupitre={openInPupitre}
              onEditCentral={() => activeTalk && setEditingMetaTalk(activeTalk)}
              onAddBranch={(title, durationMinutes, colorIndex) =>
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: [
                    ...t.branches,
                    { id: uid(), title, durationMinutes, colorIndex, isCollapsed: false, subNodes: [] },
                  ],
                }))
              }
              onUpdateBranch={(branchId, title, durationMinutes, colorIndex) =>
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: t.branches.map((b) =>
                    b.id === branchId ? { ...b, title, durationMinutes, colorIndex } : b
                  ),
                }))
              }
              onAdjustBranchDuration={(branchId, delta) =>
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: t.branches.map((b) =>
                    b.id === branchId
                      ? { ...b, durationMinutes: Math.max(1, Math.min(180, b.durationMinutes + delta)) }
                      : b
                  ),
                }))
              }
              onToggleCollapse={(branchId) =>
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: t.branches.map((b) =>
                    b.id === branchId ? { ...b, isCollapsed: !b.isCollapsed } : b
                  ),
                }))
              }
              onMoveBranch={(branchId, delta) =>
                mutateActiveTalk((t) => {
                  const arr = [...t.branches];
                  const idx = arr.findIndex((b) => b.id === branchId);
                  const next = idx + delta;
                  if (idx < 0 || next < 0 || next >= arr.length) return t;
                  [arr[idx], arr[next]] = [arr[next], arr[idx]];
                  return { ...t, branches: arr };
                })
              }
              onDeleteBranch={(branchId) =>
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: t.branches.filter((b) => b.id !== branchId),
                }))
              }
              onAddSubNode={(branchId, node) => {
                const newNodeId = uid();
                if (activeTalk && node.imagePath) {
                  saveNodeImage(buildNodeImageKey(activeTalk.id, newNodeId), node.imagePath).catch(
                    () => {
                      // Repli automatique sur localStorage
                    }
                  );
                }
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: t.branches.map((b) =>
                    b.id === branchId
                      ? { ...b, subNodes: [...b.subNodes, { ...node, id: newNodeId }] }
                      : b
                  ),
                }));
              }}
              onUpdateSubNode={(branchId, nodeId, node) => {
                if (activeTalk) {
                  const key = buildNodeImageKey(activeTalk.id, nodeId);
                  if (node.imagePath) {
                    saveNodeImage(key, node.imagePath).catch(() => {
                      // Repli automatique sur localStorage
                    });
                  } else {
                    deleteNodeImage(key).catch(() => {});
                  }
                }
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: t.branches.map((b) =>
                    b.id === branchId
                      ? {
                          ...b,
                          subNodes: b.subNodes.map((n) => (n.id === nodeId ? { ...node, id: nodeId } : n)),
                        }
                      : b
                  ),
                }));
              }}
              onMoveSubNode={(branchId, nodeId, delta) =>
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: t.branches.map((b) => {
                    if (b.id !== branchId) return b;
                    const arr = [...b.subNodes];
                    const idx = arr.findIndex((n) => n.id === nodeId);
                    const next = idx + delta;
                    if (idx < 0 || next < 0 || next >= arr.length) return b;
                    [arr[idx], arr[next]] = [arr[next], arr[idx]];
                    return { ...b, subNodes: arr };
                  }),
                }))
              }
              onDeleteSubNode={(branchId, nodeId) => {
                if (activeTalk) {
                  deleteNodeImage(buildNodeImageKey(activeTalk.id, nodeId)).catch(() => {});
                }
                mutateActiveTalk((t) => ({
                  ...t,
                  branches: t.branches.map((b) =>
                    b.id === branchId
                      ? { ...b, subNodes: b.subNodes.filter((n) => n.id !== nodeId) }
                      : b
                  ),
                }));
              }}
            />
          )}
        </main>

        {/* Mobile Bottom Navigation (< 640px) */}
        <nav className="bottom-nav" aria-label="Navigation mobile">
          <button
            className={`bottom-nav-item ${tab === 'LIBRARY' ? 'active' : ''}`}
            onClick={() => setTab('LIBRARY')}
          >
            <Library size={20} />
            <span>Bibliothèque</span>
          </button>
          <button
            className={`bottom-nav-item ${tab === 'MINDMAP' ? 'active' : ''}`}
            onClick={() => setTab('MINDMAP')}
          >
            <GitFork size={20} />
            <span>Carte Mentale</span>
          </button>
          <button
            className="bottom-nav-item"
            onClick={() => {
              if (activeTalk) openInPupitre(activeTalk);
              else showToast("Créez ou importez d'abord un plan.");
            }}
          >
            <PlayCircle size={20} />
            <span>Pupitre</span>
          </button>
        </nav>
      </div>

      {/* Print / PDF View */}
      {printTalk && (
        <div className="print-only">
          <h1>
            {printTalk.talkNumber ? `${printTalk.talkNumber} — ` : ''}
            {printTalk.title}
          </h1>
          <p>Durée totale : {getTotalDurationMinutes(printTalk)} min · Fil d'Orateur / OrateurMind</p>
          {printTalk.objective && <p><strong>Objectif :</strong> {printTalk.objective}</p>}
          {printTalk.branches.map((branch, idx) => (
            <div key={branch.id} className="print-branch">
              <h2>
                {idx + 1}. {branch.title} ({branch.durationMinutes} min)
              </h2>
              <ul>
                {branch.subNodes.map((n) => (
                  <li key={n.id}>
                    {n.type === 'VERSE_READ' && <strong>[LIRE] </strong>}
                    {n.text}
                    {n.reference && <em> ({n.reference})</em>}
                    {n.verseFullText && <blockquote>« {n.verseFullText} »</blockquote>}
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>
      )}

      {showCreateModal && (
        <TalkMetaModal
          initialTalk={null}
          onClose={() => setShowCreateModal(false)}
          onSave={(data) => handleSaveMeta(null, data)}
        />
      )}

      {editingMetaTalk && (
        <TalkMetaModal
          initialTalk={editingMetaTalk}
          onClose={() => setEditingMetaTalk(null)}
          onSave={(data) => handleSaveMeta(editingMetaTalk.id, data)}
        />
      )}

      {showImportOutlineModal && (
        <ImportOutlineModal
          onClose={() => setShowImportOutlineModal(false)}
          onImport={(imported) => {
            setTalks((prev) => [imported, ...prev]);
            setActiveTalkId(imported.id);
            setShowImportOutlineModal(false);
            setTab('MINDMAP');
            showToast('Plan importé en carte mentale');
          }}
        />
      )}

      {portalReader && (
        <StudyReaderPanel
          target={portalReader}
          asModal
          onClose={() => setPortalReader(null)}
        />
      )}

      {showSettingsModal && (
        <SettingsModal
          onClose={() => setShowSettingsModal(false)}
          onSaved={(hasKey) => {
            setSettingsVersion((v) => v + 1);
            showToast(
              hasKey
                ? 'Clé API Gemini enregistrée dans localStorage'
                : 'Clé API Gemini supprimée de ce navigateur'
            );
          }}
        />
      )}

      {toast && <div className="toast">{toast}</div>}
    </>
  );
}

export default App;
