import { expect, test } from '@playwright/test'
import { Buffer } from 'node:buffer'

test('a candidate reviews résumé text and edits the skills used for matching', async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem('jp_access_token', 'candidate-fixture'))
  await page.route('**/api/auth/me', (route) => route.fulfill({
    json: { userId: 1, email: 'candidate@example.test', role: 'JOB_SEEKER' },
  }))
  await page.route('**/api/jobs/ai/resume/text', (route) => {
    expect(route.request().headers()['content-type']).toMatch(/^multipart\/form-data;/)
    return route.fulfill({ json: { text: 'Built services with Java and Kafka.' } })
  })
  await page.route('**/api/jobs/ai/resume/analysis', (route) => {
    expect(route.request().postDataJSON()).toEqual({ text: 'Built services with Java and Kafka.', consent: true })
    return route.fulfill({
      json: { summary: 'Backend developer', skills: ['Java'], experience: [], education: [], projects: [], certifications: [] },
    })
  })
  await page.route('**/api/jobs/ai/matches', (route) => {
    expect(route.request().postDataJSON()).toEqual({ skills: ['Java', 'Kafka'], experienceYears: 2, useGemini: false })
    return route.fulfill({
      json: { mode: 'skills', jobs: [{ id: 42, title: 'Java engineer', score: 100, matchedSkills: ['Java', 'Kafka'],
        missingSkills: [], experienceRequired: 2, meetsExperience: true }] },
    })
  })

  await page.goto('/career')
  await page.getByLabel('Extract text from a PDF or DOCX').setInputFiles({
    name: 'fixture.pdf', mimeType: 'application/pdf', buffer: Buffer.from('mock document'),
  })
  await expect(page.getByLabel('Review the extracted text or paste your résumé')).toHaveValue('Built services with Java and Kafka.')
  const analyze = page.getByRole('button', { name: 'Analyze with Gemini' })
  await expect(analyze).toBeDisabled()
  await page.getByLabel('I agree to send the reviewed text to Google Gemini for analysis.').check()
  await analyze.click()
  const skills = page.getByRole('textbox', { name: 'Technical skills', exact: true })
  await expect(skills).toHaveValue('Java')
  await skills.fill('Java\nKafka')
  await page.getByRole('button', { name: 'Use draft skills' }).click()
  await page.getByLabel('Years of relevant experience (optional)').fill('2')
  await page.getByRole('button', { name: 'Find matches' }).click()
  await expect(page.getByRole('link', { name: 'Java engineer' })).toHaveAttribute('href', '/jobs?jobId=42')
  await expect(page.getByText('100% match')).toBeVisible()
})
