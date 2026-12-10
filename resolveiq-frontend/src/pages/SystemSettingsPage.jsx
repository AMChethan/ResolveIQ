import { useCallback, useEffect, useState } from "react";
import { settingsApi } from "../api/client";
import { useToast } from "../context/useToast";

export function SystemSettingsPage() {
  const toast = useToast();
  const [settings, setSettings] = useState([]);
  const [drafts, setDrafts] = useState({});
  const [loading, setLoading] = useState(true);
  const [savingKey, setSavingKey] = useState("");
  const [error, setError] = useState("");

  const loadSettings = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const list = await settingsApi.list();
      setSettings(list || []);
      const map = {};
      (list || []).forEach((item) => {
        map[item.settingKey] = item.settingValue;
      });
      setDrafts(map);
    } catch (err) {
      setError(err.message || "Failed to load system settings.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    settingsApi
      .list()
      .then((list) => {
        if (cancelled) return;
        setSettings(list || []);
        const map = {};
        (list || []).forEach((item) => {
          map[item.settingKey] = item.settingValue;
        });
        setDrafts(map);
        setError("");
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Failed to load system settings.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const handleSave = async (item) => {
    setSavingKey(item.settingKey);
    try {
      await settingsApi.update(item.settingKey, {
        settingValue: drafts[item.settingKey],
        description: item.description
      });
      toast.success(`Updated setting "${item.settingKey}".`);
      await loadSettings();
    } catch (err) {
      toast.error(err.message || "Failed to update setting.");
    } finally {
      setSavingKey("");
    }
  };

  return (
    <div className="page-stack narrow-page">
      <div>
        <p className="eyebrow">PLATFORM CONFIGURATION</p>
        <h1>System Settings</h1>
        <p className="subheading">
          Configure enterprise defaults for AI triage automation, ticket priority, and RAG search.
        </p>
      </div>

      <section className="panel">
        {error && <div className="error-message">{error}</div>}
        {loading ? (
          <div className="loading-panel">
            <div className="spinner" />
            <p>Loading configuration...</p>
          </div>
        ) : settings.length === 0 ? (
          <p className="muted-cell">No configurable settings found.</p>
        ) : (
          <div className="settings-list">
            {settings.map((item) => (
              <div key={item.settingKey} className="setting-row">
                <div className="setting-info">
                  <strong>{item.settingKey}</strong>
                  <p>{item.description}</p>
                </div>
                <div className="setting-controls">
                  <input
                    className="input-control"
                    value={drafts[item.settingKey] ?? ""}
                    onChange={(e) =>
                      setDrafts((prev) => ({ ...prev, [item.settingKey]: e.target.value }))
                    }
                    aria-label={item.settingKey}
                  />
                  <button
                    type="button"
                    className="primary-button"
                    disabled={savingKey === item.settingKey}
                    onClick={() => handleSave(item)}
                  >
                    {savingKey === item.settingKey ? "Saving..." : "Save"}
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
