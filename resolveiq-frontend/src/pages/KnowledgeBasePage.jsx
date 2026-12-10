import { useCallback, useEffect, useState } from "react";
import { knowledgeApi } from "../api/client";
import { ConfirmDialog } from "../components/ConfirmDialog";
import { useAuth } from "../context/useAuth";
import { useToast } from "../context/useToast";
import { formatDate } from "../utils/format";

export function KnowledgeBasePage() {
  const { user } = useAuth();
  const toast = useToast();
  const isAdmin = user?.role === "ADMIN";

  const [articles, setArticles] = useState([]);
  const [searchInput, setSearchInput] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [title, setTitle] = useState("");
  const [category, setCategory] = useState("");
  const [source, setSource] = useState("");
  const [content, setContent] = useState("");
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [reindexing, setReindexing] = useState(false);

  const loadArticles = useCallback(async (keyword = "") => {
    setLoading(true);
    setError("");
    try {
      const data = keyword.trim()
        ? await knowledgeApi.search(keyword.trim())
        : await knowledgeApi.list();
      setArticles(data || []);
    } catch (err) {
      setError(err.message || "Failed to load knowledge base.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    knowledgeApi
      .list()
      .then((data) => {
        if (!cancelled) {
          setArticles(data || []);
          setError("");
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Failed to load knowledge base.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const openCreateForm = () => {
    setEditingId(null);
    setTitle("");
    setCategory("");
    setSource("");
    setContent("");
    setShowForm(true);
  };

  const openEditForm = (doc) => {
    setEditingId(doc.id);
    setTitle(doc.title);
    setCategory(doc.category || "");
    setSource(doc.source || "");
    setContent(doc.content);
    setShowForm(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (!title.trim() || !content.trim()) {
      toast.error("Title and content are required.");
      return;
    }

    setSaving(true);
    try {
      const payload = {
        title: title.trim(),
        category: category.trim() || null,
        source: source.trim() || null,
        content: content.trim()
      };

      if (editingId) {
        await knowledgeApi.update(editingId, payload);
        toast.success("Knowledge article updated.");
      } else {
        await knowledgeApi.create(payload);
        toast.success("Knowledge article created.");
      }
      setShowForm(false);
      await loadArticles(searchInput);
    } catch (err) {
      toast.error(err.message || "Failed to save knowledge article.");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await knowledgeApi.remove(deleteTarget.id);
      toast.success("Knowledge article deleted.");
      setDeleteTarget(null);
      await loadArticles(searchInput);
    } catch (err) {
      toast.error(err.message || "Failed to delete article.");
    } finally {
      setDeleting(false);
    }
  };

  const handleReindex = async () => {
    setReindexing(true);
    try {
      const res = await knowledgeApi.reindex();
      toast.success(`Reindexed ${res.indexedDocuments} knowledge documents.`);
    } catch (err) {
      toast.error(err.message || "Reindexing failed.");
    } finally {
      setReindexing(false);
    }
  };

  return (
    <div className="page-stack">
      <div className="page-header-row">
        <div>
          <p className="eyebrow">ENTERPRISE KNOWLEDGE REPOSITORY</p>
          <h1>Knowledge Base</h1>
          <p className="subheading">
            Browse verified runbooks and troubleshooting guides indexed for RAG retrieval.
          </p>
        </div>

        {isAdmin && (
          <div className="action-row">
            <button
              type="button"
              className="secondary-button"
              onClick={handleReindex}
              disabled={reindexing}
            >
              {reindexing ? "Reindexing..." : "Reindex Embeddings"}
            </button>
            <button type="button" className="primary-button" onClick={openCreateForm}>
              + New KB Article
            </button>
          </div>
        )}
      </div>

      {isAdmin && showForm && (
        <form className="panel form-stack" onSubmit={handleSave}>
          <h3>{editingId ? "Edit Knowledge Article" : "Publish Knowledge Article"}</h3>
          <div className="field-group">
            <label htmlFor="kb-title">Title *</label>
            <input
              id="kb-title"
              className="input-control"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              maxLength={200}
              required
            />
          </div>
          <div className="two-col-grid">
            <div className="field-group">
              <label htmlFor="kb-category">Category</label>
              <input
                id="kb-category"
                className="input-control"
                placeholder="e.g., Network, Database, Security"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
              />
            </div>
            <div className="field-group">
              <label htmlFor="kb-source">Source / Owner</label>
              <input
                id="kb-source"
                className="input-control"
                placeholder="e.g., IT Operations Runbook"
                value={source}
                onChange={(e) => setSource(e.target.value)}
              />
            </div>
          </div>
          <div className="field-group">
            <label htmlFor="kb-content">Article Content *</label>
            <textarea
              id="kb-content"
              className="textarea-control"
              rows={5}
              value={content}
              onChange={(e) => setContent(e.target.value)}
              required
            />
          </div>
          <div className="form-actions">
            <button
              type="button"
              className="secondary-button"
              onClick={() => setShowForm(false)}
              disabled={saving}
            >
              Cancel
            </button>
            <button type="submit" className="primary-button" disabled={saving}>
              {saving ? "Saving..." : editingId ? "Update Article" : "Save Article"}
            </button>
          </div>
        </form>
      )}

      <section className="panel">
        <form
          className="filters-bar"
          onSubmit={(e) => {
            e.preventDefault();
            loadArticles(searchInput);
          }}
        >
          <input
            type="search"
            className="input-control search-input"
            placeholder="Search knowledge articles by keyword..."
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
          />
          <button type="submit" className="primary-button">
            Search
          </button>
          {searchInput && (
            <button
              type="button"
              className="secondary-button"
              onClick={() => {
                setSearchInput("");
                loadArticles("");
              }}
            >
              Clear
            </button>
          )}
        </form>

        {error && <div className="error-message">{error}</div>}

        {loading ? (
          <div className="loading-panel">
            <div className="spinner" />
            <p>Loading knowledge base...</p>
          </div>
        ) : articles.length === 0 ? (
          <div className="empty-state">
            <h3>No knowledge articles found</h3>
            <p>Try another keyword or ask an administrator to publish runbook documentation.</p>
          </div>
        ) : (
          <div className="kb-grid">
            {articles.map((doc) => (
              <article key={doc.id} className="kb-card">
                <div className="kb-card-header">
                  <div>
                    <span className="badge badge-neutral">{doc.category || "General"}</span>
                    <h3>{doc.title}</h3>
                  </div>
                  {isAdmin && (
                    <div className="action-row">
                      <button
                        type="button"
                        className="secondary-button btn-sm"
                        onClick={() => openEditForm(doc)}
                      >
                        Edit
                      </button>
                      <button
                        type="button"
                        className="danger-button btn-sm"
                        onClick={() => setDeleteTarget(doc)}
                      >
                        Delete
                      </button>
                    </div>
                  )}
                </div>
                <p className="kb-content">{doc.content}</p>
                <div className="kb-meta">
                  <span>Source: {doc.source || "Internal"}</span>
                  <span>Added: {formatDate(doc.createdAt)}</span>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Knowledge Article?"
        message={`Are you sure you want to delete "${deleteTarget?.title}" and its vector embedding?`}
        confirmLabel="Delete Article"
        danger
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
