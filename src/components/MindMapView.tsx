import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  BookOpen,
  ChevronDown,
  ChevronUp,
  Crosshair,
  Image as ImageIcon,
  Lightbulb,
  Minus,
  Moon,
  Pencil,
  Play,
  Plus,
  Sun,
  ZoomIn,
  ZoomOut,
  Bookmark,
} from 'lucide-react';
import {
  SpeechBranch,
  SpeechTalk,
  StudyReaderTarget,
  SubNode,
  getBranchColor,
  getBranchesTotalMinutes,
  getTotalDurationMinutes,
} from '../types/speech';
import { BranchModal, SubNodeModal } from './Modals';
import { StudyReaderPanel } from './StudyReaderPanel';

interface MindMapViewProps {
  talk: SpeechTalk | null;
  isDark: boolean;
  onToggleDark: () => void;
  onOpenSettings: () => void;
  settingsVersion: number;
  onOpenPupitre: (talk: SpeechTalk) => void;
  onEditCentral: () => void;
  onAddBranch: (title: string, durationMinutes: number, colorIndex: number) => void;
  onUpdateBranch: (branchId: string, title: string, durationMinutes: number, colorIndex: number) => void;
  onAdjustBranchDuration: (branchId: string, delta: number) => void;
  onToggleCollapse: (branchId: string) => void;
  onMoveBranch: (branchId: string, delta: number) => void;
  onDeleteBranch: (branchId: string) => void;
  onAddSubNode: (branchId: string, node: Omit<SubNode, 'id'>) => void;
  onUpdateSubNode: (branchId: string, nodeId: string, node: Omit<SubNode, 'id'>) => void;
  onMoveSubNode: (branchId: string, nodeId: string, delta: number) => void;
  onDeleteSubNode: (branchId: string, nodeId: string) => void;
}

export const MindMapView: React.FC<MindMapViewProps> = ({
  talk,
  isDark,
  onToggleDark,
  onOpenSettings,
  settingsVersion,
  onOpenPupitre,
  onEditCentral,
  onAddBranch,
  onUpdateBranch,
  onAdjustBranchDuration,
  onToggleCollapse,
  onMoveBranch,
  onDeleteBranch,
  onAddSubNode,
  onUpdateSubNode,
  onMoveSubNode,
  onDeleteSubNode,
}) => {
  const [zoom, setZoom] = useState(0.92);
  const [pan, setPan] = useState({ x: 0, y: 0 });
  const dragState = useRef<{ active: boolean; startX: number; startY: number; ox: number; oy: number }>({
    active: false,
    startX: 0,
    startY: 0,
    ox: 0,
    oy: 0,
  });

  const graphRef = useRef<HTMLDivElement>(null);
  const centralRef = useRef<HTMLDivElement>(null);
  const branchRefs = useRef<Record<string, HTMLDivElement | null>>({});
  const [paths, setPaths] = useState<Array<{ id: string; d: string; color: string }>>([]);

  const [showAddBranch, setShowAddBranch] = useState(false);
  const [editingBranch, setEditingBranch] = useState<SpeechBranch | null>(null);
  const [addingSubNodeBranchId, setAddingSubNodeBranchId] = useState<string | null>(null);
  const [editingSubNode, setEditingSubNode] = useState<{ branchId: string; node: SubNode } | null>(null);
  const [readerTarget, setReaderTarget] = useState<StudyReaderTarget | null>(null);
  const [isWideDesktop, setIsWideDesktop] = useState(() =>
    typeof window !== 'undefined' ? window.innerWidth >= 960 : true
  );

  useEffect(() => {
    const onResize = () => setIsWideDesktop(window.innerWidth >= 960);
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  // Keyboard shortcuts for PC (+ / - / 0 / Escape)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      if (target && ['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName)) return;
      if (e.key === '+' || e.key === '=') {
        setZoom((z) => Math.min(1.8, Number((z + 0.14).toFixed(2))));
      } else if (e.key === '-') {
        setZoom((z) => Math.max(0.42, Number((z - 0.14).toFixed(2))));
      } else if (e.key === '0') {
        setZoom(window.innerWidth >= 700 ? 0.92 : 0.72);
        setPan({ x: 0, y: 0 });
      } else if (e.key === 'Escape' && readerTarget) {
        setReaderTarget(null);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [readerTarget]);

  // Compute exact Bézier links in unscaled graph coordinates
  useLayoutEffect(() => {
    if (!talk || !graphRef.current || !centralRef.current) {
      setPaths([]);
      return;
    }
    const graphRect = graphRef.current.getBoundingClientRect();
    const centralRect = centralRef.current.getBoundingClientRect();
    const scale = zoom || 1;

    const startX = (centralRect.right - graphRect.left) / scale;
    const startY = (centralRect.top + centralRect.height / 2 - graphRect.top) / scale;

    const nextPaths = talk.branches
      .map((branch) => {
        const el = branchRefs.current[branch.id];
        if (!el) return null;
        const r = el.getBoundingClientRect();
        const endX = (r.left - graphRect.left) / scale;
        const endY = (r.top + Math.min(34, r.height / 2) - graphRect.top) / scale;
        const cpOffset = Math.max(36, (endX - startX) * 0.55);
        const d = `M ${startX} ${startY} C ${startX + cpOffset} ${startY}, ${endX - cpOffset} ${endY}, ${endX} ${endY}`;
        return { id: branch.id, d, color: getBranchColor(branch.colorIndex, isDark) };
      })
      .filter((x): x is { id: string; d: string; color: string } => x !== null);

    setPaths(nextPaths);
  }, [talk, zoom, isDark, isWideDesktop, readerTarget]);

  if (!talk) {
    return (
      <div
        style={{
          flex: 1,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          color: 'var(--text-muted)',
        }}
      >
        Sélectionnez un discours dans la Bibliothèque.
      </div>
    );
  }

  const branchesSum = getBranchesTotalMinutes(talk);
  const totalTarget = getTotalDurationMinutes(talk);
  const durationBadge =
    talk.targetDurationMinutes > 0 && branchesSum !== talk.targetDurationMinutes
      ? `${branchesSum}/${talk.targetDurationMinutes} min`
      : `${totalTarget} min`;

  const renderNodeIcon = (type: SubNode['type']) => {
    switch (type) {
      case 'VERSE_READ':
        return <BookOpen size={14} style={{ color: 'var(--node-read)' }} />;
      case 'VERSE_REF':
        return <Bookmark size={14} style={{ color: 'var(--node-ref)' }} />;
      case 'MEDIA':
        return <ImageIcon size={14} style={{ color: 'var(--node-media)' }} />;
      default:
        return <Lightbulb size={14} style={{ color: 'var(--node-idea)' }} />;
    }
  };

  return (
    <div className="split-view">
      <div
        className="mindmap-wrapper"
        onWheel={(e) => {
          e.preventDefault();
          const factor = e.deltaY < 0 ? 1.1 : 0.91;
          setZoom((z) => Math.max(0.42, Math.min(1.8, z * factor)));
        }}
        onPointerDown={(e) => {
          if ((e.target as HTMLElement).closest('button, a, input, textarea')) return;
          dragState.current = {
            active: true,
            startX: e.clientX,
            startY: e.clientY,
            ox: pan.x,
            oy: pan.y,
          };
          e.currentTarget.setPointerCapture(e.pointerId);
        }}
        onPointerMove={(e) => {
          if (!dragState.current.active) return;
          setPan({
            x: dragState.current.ox + (e.clientX - dragState.current.startX),
            y: dragState.current.oy + (e.clientY - dragState.current.startY),
          });
        }}
        onPointerUp={() => {
          dragState.current.active = false;
        }}
      >
        <div className="mindmap-toolbar">
          <div className="toolbar-group">
            <button
              className="btn btn-primary btn-sm"
              onClick={() => setShowAddBranch(true)}
            >
              <Plus size={15} /> Branche
            </button>
            <button
              className="btn btn-outline btn-sm"
              onClick={() => onOpenPupitre(talk)}
            >
              <Play size={14} /> Pupitre
            </button>
          </div>

          <div className="toolbar-group">
            <button
              className="icon-btn"
              aria-label="Dézoomer"
              onClick={() => setZoom((z) => Math.max(0.42, z - 0.14))}
            >
              <ZoomOut size={17} />
            </button>
            <span style={{ fontSize: '0.78rem', fontWeight: 700, minWidth: 42, textAlign: 'center' }}>
              {Math.round(zoom * 100)}%
            </span>
            <button
              className="icon-btn"
              aria-label="Zoomer"
              onClick={() => setZoom((z) => Math.min(1.8, z + 0.14))}
            >
              <ZoomIn size={17} />
            </button>
            <button
              className="icon-btn"
              aria-label="Recentrer"
              onClick={() => {
                setZoom(window.innerWidth >= 700 ? 0.92 : 0.72);
                setPan({ x: 0, y: 0 });
              }}
            >
              <Crosshair size={17} />
            </button>
            <button
              className="icon-btn"
              aria-label="Basculer thème clair/sombre"
              onClick={onToggleDark}
            >
              {isDark ? <Sun size={17} /> : <Moon size={17} />}
            </button>
          </div>
        </div>

        <div className="mindmap-stage">
          <div
            ref={graphRef}
            className="mindmap-graph"
            style={{
              transform: `translate(${pan.x}px, ${pan.y}px) scale(${zoom})`,
            }}
          >
            <svg className="mindmap-svg-links">
              {paths.map((p) => (
                <path
                  key={p.id}
                  d={p.d}
                  fill="none"
                  stroke={p.color}
                  strokeWidth={3.2}
                  strokeLinecap="round"
                  opacity={0.78}
                />
              ))}
            </svg>

            {/* Central Node */}
            <div ref={centralRef} className="central-node">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                <span
                  className="badge"
                  style={{ background: 'rgba(255,255,255,0.2)', color: 'inherit' }}
                >
                  {talk.talkNumber || 'Discours'}
                </span>
                <button
                  className="icon-btn"
                  style={{ color: 'inherit', minWidth: 32, minHeight: 32 }}
                  onClick={onEditCentral}
                  aria-label="Modifier le thème central"
                >
                  <Pencil size={15} />
                </button>
              </div>
              <h2>{talk.title}</h2>
              {talk.objective && <p>{talk.objective}</p>}
              <div style={{ marginTop: 4 }}>
                <span
                  className="badge"
                  style={{ background: 'rgba(255,255,255,0.22)', color: 'inherit', fontSize: '0.8rem' }}
                >
                  ⏱ {durationBadge}
                </span>
              </div>
            </div>

            {/* Branches Column */}
            <div className="branches-column">
              {talk.branches.map((branch, bIdx) => {
                const color = getBranchColor(branch.colorIndex, isDark);
                return (
                  <div
                    key={branch.id}
                    ref={(el) => {
                      branchRefs.current[branch.id] = el;
                    }}
                    className="branch-card"
                    style={{ borderLeftColor: color }}
                  >
                    <div className="branch-header">
                      <span className="branch-order" style={{ background: color }}>
                        {bIdx + 1}
                      </span>
                      <span className="branch-title">{branch.title}</span>
                      <span
                        className="badge"
                        style={{
                          background: `color-mix(in srgb, ${color} 16%, transparent)`,
                          color,
                          flexShrink: 0,
                        }}
                      >
                        {branch.durationMinutes} min
                      </span>
                    </div>

                    <div className="branch-controls">
                      <button
                        className="icon-btn"
                        style={{ minWidth: 32, minHeight: 32 }}
                        title="Retirer 1 min"
                        onClick={() => onAdjustBranchDuration(branch.id, -1)}
                      >
                        <Minus size={14} />
                      </button>
                      <button
                        className="icon-btn"
                        style={{ minWidth: 32, minHeight: 32 }}
                        title="Ajouter 1 min"
                        onClick={() => onAdjustBranchDuration(branch.id, 1)}
                      >
                        <Plus size={14} />
                      </button>
                      <button
                        className="icon-btn"
                        style={{ minWidth: 32, minHeight: 32 }}
                        disabled={bIdx === 0}
                        title="Monter la branche"
                        onClick={() => onMoveBranch(branch.id, -1)}
                      >
                        <ArrowUp size={14} />
                      </button>
                      <button
                        className="icon-btn"
                        style={{ minWidth: 32, minHeight: 32 }}
                        disabled={bIdx === talk.branches.length - 1}
                        title="Descendre la branche"
                        onClick={() => onMoveBranch(branch.id, 1)}
                      >
                        <ArrowDown size={14} />
                      </button>
                      <button
                        className="icon-btn"
                        style={{ minWidth: 32, minHeight: 32 }}
                        title="Modifier la branche"
                        onClick={() => setEditingBranch(branch)}
                      >
                        <Pencil size={14} />
                      </button>
                      <button
                        className="icon-btn"
                        style={{ minWidth: 32, minHeight: 32, marginLeft: 'auto' }}
                        title={branch.isCollapsed ? 'Déplier' : 'Plier'}
                        onClick={() => onToggleCollapse(branch.id)}
                      >
                        {branch.isCollapsed ? <ChevronDown size={16} /> : <ChevronUp size={16} />}
                      </button>
                    </div>

                    {!branch.isCollapsed && (
                      <div className="subnodes-list">
                        {branch.subNodes.map((node, nIdx) => (
                          <div key={node.id} className="subnode-card">
                            <div className="subnode-head">
                              <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                                {renderNodeIcon(node.type)}
                                {node.type === 'VERSE_READ' && (
                                  <span
                                    className="badge"
                                    style={{
                                      background: 'var(--node-read)',
                                      color: '#fff',
                                      fontSize: '0.66rem',
                                    }}
                                  >
                                    LIRE
                                  </span>
                                )}
                                {node.reference && (
                                  <button
                                    className="chip"
                                    style={{ minHeight: 24, padding: '0 8px', fontSize: '0.7rem' }}
                                    onClick={() =>
                                      setReaderTarget({
                                        reference: node.reference,
                                        noteText: node.text,
                                        localVerseText: node.verseFullText,
                                        initialSource: 'JW_STUDY_BIBLE',
                                      })
                                    }
                                  >
                                    {node.reference}
                                  </button>
                                )}
                              </div>
                              <div style={{ display: 'flex', alignItems: 'center' }}>
                                <button
                                  className="icon-btn"
                                  style={{ minWidth: 28, minHeight: 28 }}
                                  disabled={nIdx === 0}
                                  onClick={() => onMoveSubNode(branch.id, node.id, -1)}
                                  aria-label="Monter le sous-nœud"
                                >
                                  <ArrowUp size={12} />
                                </button>
                                <button
                                  className="icon-btn"
                                  style={{ minWidth: 28, minHeight: 28 }}
                                  disabled={nIdx === branch.subNodes.length - 1}
                                  onClick={() => onMoveSubNode(branch.id, node.id, 1)}
                                  aria-label="Descendre le sous-nœud"
                                >
                                  <ArrowDown size={12} />
                                </button>
                                <button
                                  className="icon-btn"
                                  style={{ minWidth: 28, minHeight: 28 }}
                                  onClick={() => setEditingSubNode({ branchId: branch.id, node })}
                                  aria-label="Modifier le sous-nœud"
                                >
                                  <Pencil size={12} />
                                </button>
                              </div>
                            </div>

                            {node.text && <p className="subnode-text">{node.text}</p>}

                            {node.imagePath && (
                              <img src={node.imagePath} alt={node.reference || 'Illustration'} className="subnode-img" />
                            )}
                          </div>
                        ))}

                        <button
                          className="btn btn-outline btn-sm"
                          style={{ width: '100%' }}
                          onClick={() => setAddingSubNodeBranchId(branch.id)}
                        >
                          <Plus size={14} /> Ajouter un sous-nœud
                        </button>
                      </div>
                    )}
                  </div>
                );
              })}

              {talk.branches.length === 0 && (
                <button
                  className="btn btn-primary"
                  onClick={() => setShowAddBranch(true)}
                >
                  <Plus size={16} /> Ajouter la première branche
                </button>
              )}
            </div>
          </div>
        </div>
      </div>

      {readerTarget && isWideDesktop && (
        <aside className="split-aside" style={{ width: 420 }}>
          <StudyReaderPanel
            target={readerTarget}
            onClose={() => setReaderTarget(null)}
          />
        </aside>
      )}

      {readerTarget && !isWideDesktop && (
        <StudyReaderPanel
          target={readerTarget}
          asModal
          onClose={() => setReaderTarget(null)}
        />
      )}

      {showAddBranch && (
        <BranchModal
          initialBranch={null}
          defaultColorIndex={talk.branches.length % 6}
          isDark={isDark}
          onClose={() => setShowAddBranch(false)}
          onSave={(title, duration, colorIndex) => {
            onAddBranch(title, duration, colorIndex);
            setShowAddBranch(false);
          }}
        />
      )}

      {editingBranch && (
        <BranchModal
          initialBranch={editingBranch}
          defaultColorIndex={editingBranch.colorIndex}
          isDark={isDark}
          onClose={() => setEditingBranch(null)}
          onSave={(title, duration, colorIndex) => {
            onUpdateBranch(editingBranch.id, title, duration, colorIndex);
            setEditingBranch(null);
          }}
          onDelete={() => {
            onDeleteBranch(editingBranch.id);
            setEditingBranch(null);
          }}
        />
      )}

      {addingSubNodeBranchId && (
        <SubNodeModal
          initialNode={null}
          onClose={() => setAddingSubNodeBranchId(null)}
          onOpenStudyReader={(ref, note, local) =>
            setReaderTarget({ reference: ref, noteText: note, localVerseText: local })
          }
          onOpenSettings={onOpenSettings}
          settingsVersion={settingsVersion}
          onSave={(node) => {
            onAddSubNode(addingSubNodeBranchId, node);
            setAddingSubNodeBranchId(null);
          }}
        />
      )}

      {editingSubNode && (
        <SubNodeModal
          initialNode={editingSubNode.node}
          onClose={() => setEditingSubNode(null)}
          onOpenStudyReader={(ref, note, local) =>
            setReaderTarget({ reference: ref, noteText: note, localVerseText: local })
          }
          onOpenSettings={onOpenSettings}
          settingsVersion={settingsVersion}
          onSave={(node) => {
            onUpdateSubNode(editingSubNode.branchId, editingSubNode.node.id, node);
            setEditingSubNode(null);
          }}
          onDelete={() => {
            onDeleteSubNode(editingSubNode.branchId, editingSubNode.node.id);
            setEditingSubNode(null);
          }}
        />
      )}
    </div>
  );
};
