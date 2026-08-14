// Reusable fields component for editing a protocol step.
import { SAMPLE_TYPE_OPTIONS } from '../../../constants/protocol';

// Shared field set for a single ProtocolStepDto — used both in the
// repeatable steps list on Create Protocol and the single-step Add/Edit
// modal on the Steps tab.
export default function StepFields({ value, onChange, idPrefix }) {
  const set = (field) => (e) => {
    const val = e.target.type === 'checkbox' ? e.target.checked : e.target.value;
    onChange({ ...value, [field]: val });
  };

  return (
    <div className="row g-3">
      <div className="col-md-3">
        <label className="form-label small">Step #</label>
        <input
          type="number"
          min={1}
          className="form-control"
          value={value.stepNumber}
          onChange={(e) => onChange({ ...value, stepNumber: Number(e.target.value) })}
          required
        />
      </div>
      <div className="col-md-4">
        <label className="form-label small">Visit Name</label>
        <input
          className="form-control"
          value={value.visitName}
          onChange={set('visitName')}
          placeholder="Enter Visit Name"
          maxLength={150}
          required
        />
      </div>
      <div className="col-md-5">
        <label className="form-label small">Day Number</label>
        <input
          type="number"
          min={0}
          className="form-control"
          value={value.dayNumber}
          onChange={(e) => onChange({ ...value, dayNumber: Number(e.target.value) })}
          placeholder="Enter Day Number"
          required
        />
      </div>

      <div className="col-12">
        <label className="form-label small">Description</label>
        <textarea
          className="form-control"
          rows={2}
          value={value.description || ''}
          onChange={set('description')}
          placeholder="Physical examination, vital signs, blood draw…"
          maxLength={1000}
        />
      </div>

      <div className="col-md-4 d-flex align-items-center">
        <div className="form-check mt-4">
          <input
            type="checkbox"
            className="form-check-input"
            id={`${idPrefix}-test-required`}
            checked={!!value.testRequired}
            onChange={set('testRequired')}
          />
          <label className="form-check-label small" htmlFor={`${idPrefix}-test-required`}>
            Lab test required
          </label>
        </div>
      </div>
      <div className="col-md-4">
        <label className="form-label small">Test Name</label>
        <input
          className="form-control"
          value={value.testName || ''}
          onChange={set('testName')}
          placeholder="Enter Test Name"
          disabled={!value.testRequired}
          required={!!value.testRequired}
          maxLength={200}
        />
      </div>
      <div className="col-md-4">
        <label className="form-label small">Sample Type</label>
        <select className="form-select" value={value.sampleType || ''} onChange={set('sampleType')}>
          <option value="">None</option>
          {SAMPLE_TYPE_OPTIONS.map((t) => (
            <option key={t} value={t}>
              {t}
            </option>
          ))}
        </select>
      </div>

      <div className="col-12">
        <label className="form-label small">Eligibility / Criteria Notes</label>
        <textarea
          className="form-control"
          rows={2}
          value={value.criteria || ''}
          onChange={set('criteria')}
          placeholder="Enter Notes"
          maxLength={1000}
        />
      </div>
    </div>
  );
}
