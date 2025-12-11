import React, { useEffect, useState } from 'react';
import Navigation from '../components/Navigation';
import { adminService, SystemConfig as SystemConfigType } from '../services/adminService';
import './SystemConfig.css';

const SystemConfig: React.FC = () => {
  const [config, setConfig] = useState<SystemConfigType | null>(null);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  
  // Form state
  const [pricingMultiplier, setPricingMultiplier] = useState<number>(1.0);
  const [matchingRadius, setMatchingRadius] = useState<number>(5.0);
  const [surgeEnabled, setSurgeEnabled] = useState<boolean>(true);

  useEffect(() => {
    fetchConfig();
  }, []);

  const fetchConfig = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getSystemConfig();
      setConfig(data);
      setPricingMultiplier(data.pricingMultiplier);
      setMatchingRadius(data.matchingRadius);
      setSurgeEnabled(data.surgeEnabled);
    } catch (err: any) {
      setError(err.message || 'Failed to fetch system configuration');
    } finally {
      setLoading(false);
    }
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSaving(true);

    try {
      const updatedConfig = await adminService.updateSystemConfig({
        pricingMultiplier,
        matchingRadius,
        surgeEnabled,
      });
      
      setConfig(updatedConfig);
      setSuccess('Configuration updated successfully!');
      
      // Clear success message after 3 seconds
      setTimeout(() => setSuccess(''), 3000);
    } catch (err: any) {
      setError(err.message || 'Failed to update configuration');
    } finally {
      setSaving(false);
    }
  };

  const handleReset = () => {
    if (config) {
      setPricingMultiplier(config.pricingMultiplier);
      setMatchingRadius(config.matchingRadius);
      setSurgeEnabled(config.surgeEnabled);
      setError('');
      setSuccess('');
    }
  };

  return (
    <div className="system-config-page">
      <Navigation />
      <div className="system-config-content">
        <h1>System Configuration</h1>
        
        {error && <div className="error-banner">{error}</div>}
        {success && <div className="success-banner">{success}</div>}
        
        {loading ? (
          <div className="loading">Loading configuration...</div>
        ) : (
          <div className="config-container">
            <div className="config-info">
              <h2>ℹ️ Configuration Guidelines</h2>
              <ul>
                <li><strong>Pricing Multiplier:</strong> Base multiplier for fare calculations (1.0 = normal, 1.5 = 50% increase)</li>
                <li><strong>Matching Radius:</strong> Maximum distance (in km) to search for available drivers</li>
                <li><strong>Surge Pricing:</strong> Enable or disable dynamic surge pricing based on demand</li>
              </ul>
              <p className="warning-text">
                ⚠️ Changes to these settings will affect all new ride requests immediately.
              </p>
            </div>

            <form onSubmit={handleSave} className="config-form">
              <div className="form-section">
                <h3>Pricing Settings</h3>
                
                <div className="form-group">
                  <label htmlFor="pricingMultiplier">
                    Pricing Multiplier
                    <span className="current-value">Current: {config?.pricingMultiplier}x</span>
                  </label>
                  <div className="input-with-slider">
                    <input
                      type="range"
                      id="pricingMultiplier"
                      min="0.5"
                      max="3.0"
                      step="0.1"
                      value={pricingMultiplier}
                      onChange={(e) => setPricingMultiplier(parseFloat(e.target.value))}
                      className="slider"
                    />
                    <input
                      type="number"
                      min="0.5"
                      max="3.0"
                      step="0.1"
                      value={pricingMultiplier}
                      onChange={(e) => setPricingMultiplier(parseFloat(e.target.value))}
                      className="number-input"
                    />
                  </div>
                  <p className="help-text">
                    Adjust the base pricing multiplier (0.5x to 3.0x)
                  </p>
                </div>

                <div className="form-group">
                  <label htmlFor="surgeEnabled">
                    Surge Pricing
                    <span className="current-value">
                      Current: {config?.surgeEnabled ? 'Enabled' : 'Disabled'}
                    </span>
                  </label>
                  <div className="toggle-switch">
                    <input
                      type="checkbox"
                      id="surgeEnabled"
                      checked={surgeEnabled}
                      onChange={(e) => setSurgeEnabled(e.target.checked)}
                      className="toggle-input"
                    />
                    <label htmlFor="surgeEnabled" className="toggle-label">
                      <span className="toggle-button"></span>
                    </label>
                    <span className="toggle-text">
                      {surgeEnabled ? 'Enabled' : 'Disabled'}
                    </span>
                  </div>
                  <p className="help-text">
                    Enable dynamic pricing based on demand and supply
                  </p>
                </div>
              </div>

              <div className="form-section">
                <h3>Matching Settings</h3>
                
                <div className="form-group">
                  <label htmlFor="matchingRadius">
                    Matching Radius (km)
                    <span className="current-value">Current: {config?.matchingRadius} km</span>
                  </label>
                  <div className="input-with-slider">
                    <input
                      type="range"
                      id="matchingRadius"
                      min="1"
                      max="20"
                      step="0.5"
                      value={matchingRadius}
                      onChange={(e) => setMatchingRadius(parseFloat(e.target.value))}
                      className="slider"
                    />
                    <input
                      type="number"
                      min="1"
                      max="20"
                      step="0.5"
                      value={matchingRadius}
                      onChange={(e) => setMatchingRadius(parseFloat(e.target.value))}
                      className="number-input"
                    />
                  </div>
                  <p className="help-text">
                    Maximum distance to search for available drivers (1 km to 20 km)
                  </p>
                </div>
              </div>

              <div className="form-actions">
                <button
                  type="button"
                  onClick={handleReset}
                  className="btn-reset"
                  disabled={saving}
                >
                  Reset
                </button>
                <button
                  type="submit"
                  className="btn-save"
                  disabled={saving}
                >
                  {saving ? 'Saving...' : 'Save Configuration'}
                </button>
              </div>
            </form>

            <div className="config-preview">
              <h3>Current Configuration Preview</h3>
              <div className="preview-grid">
                <div className="preview-item">
                  <span className="preview-label">Pricing Multiplier:</span>
                  <span className="preview-value">{pricingMultiplier}x</span>
                </div>
                <div className="preview-item">
                  <span className="preview-label">Matching Radius:</span>
                  <span className="preview-value">{matchingRadius} km</span>
                </div>
                <div className="preview-item">
                  <span className="preview-label">Surge Pricing:</span>
                  <span className={`preview-value ${surgeEnabled ? 'enabled' : 'disabled'}`}>
                    {surgeEnabled ? '✓ Enabled' : '✗ Disabled'}
                  </span>
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default SystemConfig;
