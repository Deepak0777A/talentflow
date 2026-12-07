import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import SectionCard from '../components/SectionCard'
import { ErrorMessage, SuccessMessage } from '../components/Message'
import { EmptyState, ListSkeleton } from '../components/StateBlocks'
import { useConfirm } from '../components/ConfirmDialogProvider'
import { useAuth } from '../context/AuthContext'
import { api, getErrorMessage } from '../lib/api'

const jobDefault = {
  title: '',
  description: '',
  companyId: '',
  location: '',
  jobType: 'FULL_TIME',
  minSalary: '',
  maxSalary: '',
  experienceRequired: '',
  applicationDeadline: '',
  skills: '',
}

const PAGE_SIZE = 10
const jobTypes = {
  FULL_TIME: 'Full-time',
  PART_TIME: 'Part-time',
  CONTRACT: 'Contract',
}

function asJobList(payload) {
  if (Array.isArray(payload)) return payload
  if (Array.isArray(payload?.content)) return payload.content
  return []
}

function asPageMeta(payload) {
  if (!payload || Array.isArray(payload) || !Array.isArray(payload.content)) return null
  return {
    number: payload.number ?? 0,
    totalPages: payload.totalPages ?? 1,
    totalElements: payload.totalElements ?? payload.content.length,
    first: payload.first ?? payload.number === 0,
    last: payload.last ?? payload.number >= (payload.totalPages ?? 1) - 1,
  }
}

export default function JobsPage() {
  const { role } = useAuth()
  const confirm = useConfirm()
  const [params] = useSearchParams()
  const requestedJob = params.get('jobId')
  const isJobSeeker = role === 'JOB_SEEKER'
  const [jobs, setJobs] = useState([])
  const [pageMeta, setPageMeta] = useState(null)
  const [activeView, setActiveView] = useState('all')
  const [filters, setFilters] = useState({
    keyword: '',
    location: '',
    jobType: '',
    minSalary: '',
    maxExperience: '',
  })
  const [form, setForm] = useState(jobDefault)
  const [updateJobId, setUpdateJobId] = useState('')
  const [jobIdLookup, setJobIdLookup] = useState('')
  const [companyIdLookup, setCompanyIdLookup] = useState('')
  const [statusJobId, setStatusJobId] = useState('')
  const [statusValue, setStatusValue] = useState('OPEN')
  const [deleteJobId, setDeleteJobId] = useState('')
  const [isLoadingJobs, setIsLoadingJobs] = useState(true)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [savedJobIds, setSavedJobIds] = useState(new Set())
  const [showSavedOnly, setShowSavedOnly] = useState(false)
  const [isDrafting, setIsDrafting] = useState(false)
  const [draftError, setDraftError] = useState('')
  const [searchNotice, setSearchNotice] = useState('')
  const [openedAt] = useState(Date.now)

  async function loadSavedJobIds() {
    if (!isJobSeeker) return
    try {
      const response = await api.get('/api/jobs/saved/ids')
      setSavedJobIds(new Set(response.data || []))
    } catch {
      // Non-critical: bookmark state just won't be pre-filled.
    }
  }

  async function loadJobs(targetPage = 0) {
    setSearchNotice('')
    setError('')
    setIsLoadingJobs(true)
    try {
      const response = await api.get('/api/jobs', { params: { page: targetPage, size: PAGE_SIZE } })
      setJobs(asJobList(response.data))
      setPageMeta(asPageMeta(response.data))
      setShowSavedOnly(false)
      setActiveView('all')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingJobs(false)
    }
  }

  async function loadSavedJobs() {
    setSearchNotice('')
    setError('')
    setIsLoadingJobs(true)
    try {
      const response = await api.get('/api/jobs/saved')
      setJobs(asJobList(response.data))
      setPageMeta(null)
      setShowSavedOnly(true)
      setActiveView('saved')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingJobs(false)
    }
  }

  async function toggleSaveJob(jobId) {
    setError('')
    const alreadySaved = savedJobIds.has(jobId)
    try {
      if (alreadySaved) {
        await api.delete(`/api/jobs/${jobId}/save`)
        setSavedJobIds((prev) => {
          const next = new Set(prev)
          next.delete(jobId)
          return next
        })
        if (showSavedOnly) setJobs((prev) => prev.filter((job) => job.id !== jobId))
      } else {
        await api.post(`/api/jobs/${jobId}/save`)
        setSavedJobIds((prev) => new Set(prev).add(jobId))
      }
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  async function fetchSearchResults(targetPage = 0) {
    setSearchNotice('')
    setError('')
    setIsLoadingJobs(true)
    try {
      const response = await api.get('/api/jobs/search', {
        params: {
          keyword: filters.keyword || undefined,
          location: filters.location || undefined,
          jobType: filters.jobType || undefined,
          minSalary: filters.minSalary ? Number(filters.minSalary) : undefined,
          maxExperience: filters.maxExperience ? Number(filters.maxExperience) : undefined,
          page: targetPage,
          size: PAGE_SIZE,
        },
      })
      setJobs(asJobList(response.data))
      setPageMeta(asPageMeta(response.data))
      setShowSavedOnly(false)
      setActiveView('search')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingJobs(false)
    }
  }

  function searchJobs(event) {
    event.preventDefault()
    fetchSearchResults(0)
  }

  async function searchSemantically() {
    setError('')
    setSearchNotice('')
    setIsLoadingJobs(true)
    try {
      const { data } = await api.get('/api/jobs/search/semantic', {
        params: {
          q: filters.keyword.trim(),
          location: filters.location || undefined,
          jobType: filters.jobType || undefined,
          maxExperience: filters.maxExperience || undefined,
          minSalary: filters.minSalary || undefined,
        },
        timeout: 25000,
      })
      setJobs(asJobList(data.jobs))
      setPageMeta(null)
      setShowSavedOnly(false)
      setActiveView('search')
      setSearchNotice(data.mode === 'keyword' ? 'Showing keyword results. Semantic search is unavailable.' : '')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingJobs(false)
    }
  }

  function goToPage(targetPage) {
    if (activeView === 'search') {
      fetchSearchResults(targetPage)
    } else {
      loadJobs(targetPage)
    }
  }

  async function draftDescription() {
    const { title, location, jobType, skills, experienceRequired } = form
    setDraftError('')
    setIsDrafting(true)
    try {
      const { data } = await api.post(
        '/api/jobs/ai/description',
        {
          title: title.trim(), location, jobType: jobTypes[jobType] || jobType, skills,
          experienceRequired: experienceRequired ? Number(experienceRequired) : null,
        },
        { timeout: 30000 },
      )
      setForm((current) => {
        const sameJob = current.title === title && current.location === location &&
          current.jobType === jobType && current.skills === skills &&
          current.experienceRequired === experienceRequired

        return sameJob && !current.description.trim()
          ? { ...current, description: data.description }
          : current
      })
    } catch (err) {
      setDraftError(getErrorMessage(err))
    } finally {
      setIsDrafting(false)
    }
  }

  async function updateJob(event) {
    event.preventDefault()
    setError('')
    setSuccess('')

    try {
      await api.put(`/api/jobs/${updateJobId}`, {
        ...form,
        companyId: Number(form.companyId),
        minSalary: form.minSalary ? Number(form.minSalary) : 0,
        maxSalary: form.maxSalary ? Number(form.maxSalary) : 0,
        experienceRequired: form.experienceRequired ? Number(form.experienceRequired) : 0,
        applicationDeadline: form.applicationDeadline ? new Date(form.applicationDeadline).toISOString() : null,
        skills: form.skills
          .split(',')
          .map((x) => x.trim())
          .filter(Boolean),
      })
      setSuccess('Job updated successfully')
      setUpdateJobId('')
      loadJobs()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  async function createJob(event) {
    event.preventDefault()
    setError('')
    setSuccess('')

    try {
      await api.post('/api/jobs', {
        ...form,
        companyId: Number(form.companyId),
        minSalary: form.minSalary ? Number(form.minSalary) : undefined,
        maxSalary: form.maxSalary ? Number(form.maxSalary) : undefined,
        experienceRequired: form.experienceRequired ? Number(form.experienceRequired) : 0,
        applicationDeadline: form.applicationDeadline ? new Date(form.applicationDeadline).toISOString() : null,
        skills: form.skills
          .split(',')
          .map((x) => x.trim())
          .filter(Boolean),
      })
      setSuccess('Job posted successfully')
      setForm(jobDefault)
      loadJobs()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  async function getJobById(event) {
    event.preventDefault()
    await fetchJobById(jobIdLookup)
  }

  async function fetchJobById(id) {
    setError('')
    setSuccess('')
    setSearchNotice('')
    setIsLoadingJobs(true)
    try {
      const response = await api.get(`/api/jobs/${id}`)
      setJobs(response.data ? [response.data] : [])
      setPageMeta(null)
      setShowSavedOnly(false)
      setActiveView('all')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingJobs(false)
    }
  }

  useEffect(() => {
    if (requestedJob && /^\d+$/.test(requestedJob)) {
      fetchJobById(requestedJob)
    } else {
      loadJobs()
    }
    loadSavedJobIds()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [requestedJob])

  async function getJobsByCompany(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    setIsLoadingJobs(true)
    try {
      const response = await api.get(`/api/jobs/company/${companyIdLookup}`)
      setJobs(asJobList(response.data))
      setPageMeta(null)
      setSuccess('Loaded jobs by company')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setIsLoadingJobs(false)
    }
  }

  async function updateJobStatus(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    try {
      await api.patch(`/api/jobs/${statusJobId}/status`, null, { params: { status: statusValue } })
      setSuccess('Job status updated')
      loadJobs()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  async function deleteJob(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    const confirmed = await confirm({
      title: `Delete job #${deleteJobId}?`,
      message: 'This permanently removes the job listing. This cannot be undone.',
      confirmLabel: 'Delete job',
    })
    if (!confirmed) return
    try {
      await api.delete(`/api/jobs/${deleteJobId}`)
      setSuccess('Job deleted')
      setDeleteJobId('')
      loadJobs()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  const canCreate = role === 'RECRUITER' || role === 'ADMIN'

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="page-title">Jobs</h1>
          <p className="mt-2 text-sm text-slate-600">Find openings by keyword or location.</p>
        </div>
        {canCreate ? <Link to="/jobs#post-job" className="btn btn-primary">Post a job</Link> : null}
      </div>

      <SectionCard title="Search jobs">
        <ErrorMessage text={error} />
        <SuccessMessage text={success} />

        <form onSubmit={searchJobs}>
          <div className="grid items-end gap-3 sm:grid-cols-[1.3fr_1fr_auto]">
            <label>
              <span className="field-label">Keyword</span>
              <input
                className="input"
                placeholder="Job title or keyword"
                value={filters.keyword}
                onChange={(event) => setFilters((prev) => ({ ...prev, keyword: event.target.value }))}
              />
            </label>
            <label>
              <span className="field-label">Location</span>
              <input
                className="input"
                placeholder="City or remote"
                value={filters.location}
                onChange={(event) => setFilters((prev) => ({ ...prev, location: event.target.value }))}
              />
            </label>
            <div className="flex flex-wrap gap-2">
              <button type="submit" className="btn btn-primary">Search</button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={searchSemantically}
                disabled={!filters.keyword.trim() || isLoadingJobs}
              >
                Semantic search
              </button>
            </div>
          </div>

          <details className="disclosure mt-4">
            <summary>More filters</summary>
            <div className="grid gap-3 pb-3 sm:grid-cols-3">
              <label>
                <span className="field-label">Job type</span>
                <select
                  className="input"
                  value={filters.jobType}
                  onChange={(event) => setFilters((prev) => ({ ...prev, jobType: event.target.value }))}
                >
                  <option value="">Any type</option>
                  {Object.entries(jobTypes).map(([value, label]) => (
                    <option key={value} value={value}>{label}</option>
                  ))}
                </select>
              </label>
              <label>
                <span className="field-label">Minimum salary</span>
                <input
                  className="input"
                  inputMode="decimal"
                  value={filters.minSalary}
                  onChange={(event) => setFilters((prev) => ({ ...prev, minSalary: event.target.value }))}
                />
              </label>
              <label>
                <span className="field-label">Maximum experience (years)</span>
                <input
                  className="input"
                  inputMode="numeric"
                  value={filters.maxExperience}
                  onChange={(event) => setFilters((prev) => ({ ...prev, maxExperience: event.target.value }))}
                />
              </label>
            </div>
          </details>
        </form>

        <details className="disclosure">
          <summary>Look up by ID</summary>
          <div className="grid gap-3 pb-3 md:grid-cols-2">
            <form className="flex gap-2" onSubmit={getJobById}>
              <input
                className="input flex-1"
                aria-label="Job ID"
                placeholder="Job ID"
                pattern="[0-9]+"
                required
                value={jobIdLookup}
                onChange={(event) => setJobIdLookup(event.target.value)}
              />
              <button type="submit" className="btn btn-secondary btn-sm">
                Find job
              </button>
            </form>
            <form className="flex gap-2" onSubmit={getJobsByCompany}>
              <input
                className="input flex-1"
                aria-label="Company ID"
                placeholder="Company ID"
                value={companyIdLookup}
                onChange={(event) => setCompanyIdLookup(event.target.value)}
              />
              <button type="submit" className="btn btn-secondary btn-sm">
                Find jobs
              </button>
            </form>
          </div>
        </details>
      </SectionCard>

      <SectionCard
        title={showSavedOnly ? 'Saved jobs' : activeView === 'search' ? 'Search results' : 'Job listings'}
        right={
          pageMeta ? <span className="text-sm text-slate-600">{pageMeta.totalElements} {pageMeta.totalElements === 1 ? 'job' : 'jobs'}</span> : null
        }
      >
        {searchNotice ? <p role="status" className="mb-3 text-sm text-slate-600">{searchNotice}</p> : null}
        {isJobSeeker ? (
          <div className="choice-group w-fit" role="group" aria-label="Job listings">
            <button
              type="button"
              onClick={() => loadJobs(0)}
              aria-pressed={!showSavedOnly}
              className="choice-option"
            >
              All jobs
            </button>
            <button
              type="button"
              onClick={loadSavedJobs}
              aria-pressed={showSavedOnly}
              className="choice-option"
            >
              Saved jobs
            </button>
          </div>
        ) : null}

        {isLoadingJobs ? <ListSkeleton rows={4} /> : null}

        {!isLoadingJobs && jobs.length === 0 ? (
          <EmptyState
            title={showSavedOnly ? 'No saved jobs yet' : 'No jobs found'}
            message={
              showSavedOnly
                ? 'Save a listing to find it here later.'
                : 'Try a different keyword, location, or set of filters.'
            }
          />
        ) : null}

        {!isLoadingJobs && jobs.length > 0 ? (
          <div className="mt-4 grid gap-3">
            {jobs.map((job) => (
              <article key={job.id} className="item-card sm:p-5">
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <h3 className="text-lg font-semibold tracking-tight break-words">{job.title}</h3>
                    {job.companyName ? (
                      <p className="mt-1 text-sm font-semibold text-slate-700">{job.companyName}</p>
                    ) : null}
                  </div>
                  {isJobSeeker ? (
                    <button
                      type="button"
                      onClick={() => toggleSaveJob(job.id)}
                      aria-label={savedJobIds.has(job.id) ? 'Unsave job' : 'Save job'}
                      aria-pressed={savedJobIds.has(job.id)}
                      className={`btn btn-sm shrink-0 ${
                        savedJobIds.has(job.id) ? 'btn-warning' : 'btn-secondary'
                      }`}
                    >
                      {savedJobIds.has(job.id) ? 'Saved' : 'Save'}
                    </button>
                  ) : null}
                </div>
                <p className="mt-2 text-sm text-slate-600">
                  {[job.location, jobTypes[job.jobType] || job.jobType].filter(Boolean).join(' · ')}
                </p>
                <p className="mt-3 max-w-prose text-sm leading-relaxed break-words text-slate-700">{job.description}</p>
                {job.applicationDeadline ? (
                  <p className="mt-2 text-sm text-slate-600">
                    Applications close {new Date(job.applicationDeadline).toLocaleString()}
                  </p>
                ) : null}
                <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                  <div className="flex flex-wrap gap-2">
                    {job.status ? <span className="badge">{job.status[0] + job.status.slice(1).toLowerCase()}</span> : null}
                    {job.source && job.source !== 'RECRUITER' ? (
                      <span className="badge">{job.source.replaceAll('_', ' ')}</span>
                    ) : null}
                  </div>
                  {job.externalUrl ? (
                    <a
                      href={job.externalUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="btn btn-secondary btn-sm"
                    >
                      View original listing <span aria-hidden="true">&nearr;</span>
                    </a>
                  ) : isJobSeeker && job.status === 'OPEN' &&
                      (!job.applicationDeadline || Date.parse(job.applicationDeadline) > openedAt) ? (
                    <Link to={`/applications?jobId=${job.id}#apply`} className="btn btn-primary btn-sm">
                      Apply
                    </Link>
                  ) : null}
                  {isJobSeeker && job.status === 'OPEN' &&
                      (!job.applicationDeadline || Date.parse(job.applicationDeadline) > openedAt) ? (
                    <Link to={`/career?jobId=${job.id}#interview-prep`} className="btn btn-secondary btn-sm">
                      Practice interview
                    </Link>
                  ) : null}
                </div>
              </article>
            ))}
          </div>
        ) : null}

        {!isLoadingJobs && pageMeta && pageMeta.totalPages > 1 ? (
          <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
            <p className="text-xs text-slate-500">
              Page {pageMeta.number + 1} of {pageMeta.totalPages} &middot; {pageMeta.totalElements} job
              {pageMeta.totalElements === 1 ? '' : 's'} total
            </p>
            <div className="flex gap-2">
              <button
                type="button"
                disabled={pageMeta.first}
                onClick={() => goToPage(pageMeta.number - 1)}
                className="btn btn-secondary btn-sm"
              >
                &larr; Previous
              </button>
              <button
                type="button"
                disabled={pageMeta.last}
                onClick={() => goToPage(pageMeta.number + 1)}
                className="btn btn-secondary btn-sm"
              >
                Next &rarr;
              </button>
            </div>
          </div>
        ) : null}
      </SectionCard>

      {canCreate ? (
        <SectionCard id="post-job" title="Post a job">
          <form className="grid gap-3 md:grid-cols-2" onSubmit={createJob}>
            <input
              className="input"
              placeholder="Title"
              required
              value={form.title}
              onChange={(event) => setForm((prev) => ({ ...prev, title: event.target.value }))}
            />
            <input
              className="input"
              placeholder="Company ID"
              required
              value={form.companyId}
              onChange={(event) => setForm((prev) => ({ ...prev, companyId: event.target.value }))}
            />
            <input
              className="input"
              placeholder="Location"
              required
              value={form.location}
              onChange={(event) => setForm((prev) => ({ ...prev, location: event.target.value }))}
            />
            <select
              className="input"
              value={form.jobType}
              onChange={(event) => setForm((prev) => ({ ...prev, jobType: event.target.value }))}
            >
              {Object.entries(jobTypes).map(([value, label]) => (
                <option key={value} value={value}>{label}</option>
              ))}
            </select>
            <input
              className="input"
              placeholder="Min salary"
              value={form.minSalary}
              onChange={(event) => setForm((prev) => ({ ...prev, minSalary: event.target.value }))}
            />
            <input
              className="input"
              placeholder="Max salary"
              value={form.maxSalary}
              onChange={(event) => setForm((prev) => ({ ...prev, maxSalary: event.target.value }))}
            />
            <input
              className="input"
              placeholder="Experience required"
              value={form.experienceRequired}
              onChange={(event) =>
                setForm((prev) => ({ ...prev, experienceRequired: event.target.value }))
              }
            />
            <input
              className="input"
              placeholder="Skills (comma-separated)"
              value={form.skills}
              onChange={(event) => setForm((prev) => ({ ...prev, skills: event.target.value }))}
            />
            <label className="md:col-span-2">
              <span className="field-label">Application deadline (optional)</span>
              <input className="input" type="datetime-local" value={form.applicationDeadline}
                onChange={(event) => setForm((prev) => ({ ...prev, applicationDeadline: event.target.value }))} />
            </label>
            <div className="md:col-span-2">
              <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
                <label htmlFor="job-description" className="text-sm font-semibold">Description</label>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={draftDescription}
                  disabled={isDrafting || !form.title.trim() || Boolean(form.description.trim())}
                  aria-describedby="job-description-hint"
                >
                  {isDrafting ? 'Drafting…' : 'Draft with Gemini'}
                </button>
              </div>
              <ErrorMessage text={draftError} />
              <textarea
                id="job-description"
                className="input"
                rows={6}
                required
                value={form.description}
                onChange={(event) => setForm((prev) => ({ ...prev, description: event.target.value }))}
              />
              <p id="job-description-hint" className="field-hint mt-1" aria-live="polite">
                {isDrafting
                  ? 'Gemini is generating a draft. You can still write your own description.'
                  : 'Enter a title to start a draft. Review it before publishing.'}
              </p>
            </div>
            <button
              type="submit"
              className="btn btn-dark md:col-span-2"
            >
              Publish Job
            </button>
          </form>

          <details className="disclosure mt-5">
            <summary>Manage existing jobs</summary>
            <div className="grid gap-3 md:grid-cols-2">
              <form className="item-card grid gap-3" onSubmit={updateJob}>
                <p className="text-sm font-semibold text-slate-700">Edit a job</p>
                <p className="field-hint">Use the fields above for the new details.</p>
                <input
                  className="input"
                  placeholder="Job ID to update"
                  value={updateJobId}
                  onChange={(event) => setUpdateJobId(event.target.value)}
                />
                <button type="submit" className="btn btn-dark">
                  Save job changes
                </button>
              </form>

              <form className="item-card grid gap-3" onSubmit={updateJobStatus}>
                <p className="text-sm font-semibold text-slate-700">Change job status</p>
                <input
                  className="input"
                  placeholder="Job ID"
                  value={statusJobId}
                  onChange={(event) => setStatusJobId(event.target.value)}
                />
                <select
                  className="input"
                  value={statusValue}
                  onChange={(event) => setStatusValue(event.target.value)}
                >
                  <option value="OPEN">OPEN</option>
                  <option value="CLOSED">CLOSED</option>
                  <option value="DRAFT">DRAFT</option>
                </select>
                <button type="submit" className="btn btn-warning">
                  Update Status
                </button>
              </form>

              <form className="item-card grid gap-3 md:col-span-2" onSubmit={deleteJob}>
                <p className="text-sm font-semibold text-slate-700">Delete a job</p>
                <input
                  className="input"
                  placeholder="Job ID"
                  value={deleteJobId}
                  onChange={(event) => setDeleteJobId(event.target.value)}
                />
                <button type="submit" className="btn btn-danger">
                  Delete Job
                </button>
              </form>
            </div>
          </details>
        </SectionCard>
      ) : null}
    </div>
  )
}
