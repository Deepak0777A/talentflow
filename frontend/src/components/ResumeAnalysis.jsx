import { useState } from 'react'
import SectionCard from './SectionCard'
import { ErrorMessage } from './Message'
import JobMatches from './JobMatches'
import { api, getErrorMessage } from '../lib/api'

const sections = [
  ['skills', 'Technical skills'],
  ['experience', 'Work experience'],
  ['education', 'Education'],
  ['projects', 'Projects'],
  ['certifications', 'Certifications'],
]

export default function ResumeAnalysis() {
  const [text, setText] = useState('')
  const [consent, setConsent] = useState(false)
  const [draft, setDraft] = useState(null)
  const [error, setError] = useState('')
  const [extracting, setExtracting] = useState(false)
  const [analysing, setAnalysing] = useState(false)
  const busy = extracting || analysing

  async function extract(event) {
    const file = event.target.files[0]
    event.target.value = ''
    if (!file) return
    setError('')
    if (file.size > 2 * 1024 * 1024) {
      setError('Choose a PDF or DOCX file up to 2 MB.')
      return
    }
    setExtracting(true)
    try {
      const form = new FormData()
      form.append('file', file)
      const { data } = await api.post('/api/jobs/ai/resume/text', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      setText(data.text)
      setDraft(null)
      setConsent(false)
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setExtracting(false)
    }
  }

  async function analyse(event) {
    event.preventDefault()
    if (!consent || !text.trim()) return
    setError('')
    setAnalysing(true)
    try {
      const { data } = await api.post('/api/jobs/ai/resume/analysis', { text: text.trim(), consent }, { timeout: 25000 })
      const editableSections = sections.map(([key]) => [key, data[key].join('\n')])
      setDraft({ summary: data.summary, ...Object.fromEntries(editableSections) })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setAnalysing(false)
    }
  }

  return (
    <div className="space-y-6">
      <SectionCard id="resume-analysis" title="Résumé analysis">
        <ErrorMessage text={error} />
        <form className="grid gap-3" onSubmit={analyse}>
          <label>
            <span className="field-label">Extract text from a PDF or DOCX</span>
            <input className="input" type="file" accept=".pdf,.docx" disabled={busy} onChange={extract} />
            <span className="field-hint" role="status">{extracting ? 'Extracting text…' : 'Maximum file size is 2 MB.'}</span>
          </label>
          <label>
            <span className="field-label">Review the extracted text or paste your résumé</span>
            <textarea className="input" rows={6} required maxLength={12000} disabled={busy} value={text}
              onChange={(event) => { setText(event.target.value); setConsent(false) }} />
            <span className="field-hint">Remove names, addresses, and other personal details before sending.</span>
          </label>
          <label className="flex items-start gap-2 text-sm">
            <input className="mt-1" type="checkbox" required checked={consent} disabled={busy}
              onChange={(event) => setConsent(event.target.checked)} />
            I agree to send the reviewed text to Google Gemini for analysis.
          </label>
          <button className="btn btn-primary w-fit" disabled={busy || !consent || !text.trim()}>
            {analysing ? 'Analyzing résumé…' : 'Analyze with Gemini'}
          </button>
        </form>
        {draft ? (
          <div className="item-card mt-4">
            <h3 className="font-semibold" role="status">Review and correct your draft</h3>
            <p className="field-hint">The draft is available while this page is open.</p>
            <div className="mt-3 grid gap-3 sm:grid-cols-2">
              {[['summary', 'Professional summary'], ...sections].map(([key, label]) => (
                <label key={key}>
                  <span className="field-label">{label}</span>
                  <textarea className="input" rows={3} value={draft[key]}
                    onChange={(event) => setDraft({ ...draft, [key]: event.target.value })} />
                </label>
              ))}
            </div>
          </div>
        ) : null}
      </SectionCard>
      <JobMatches draftSkills={draft?.skills} />
    </div>
  )
}
