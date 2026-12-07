import { expect, test } from '@playwright/test'

test('auth page shows the sign-in form and each account type', async ({ page }) => {
  await page.goto('/auth')

  await expect(page.getByRole('heading', { name: 'Welcome back' })).toBeVisible()
  await expect(page.getByLabel('Email address')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Candidate Login' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Employer Login' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Admin Login' })).toBeVisible()
})

test('protected route redirects unauthenticated users to auth', async ({ page }) => {
  await page.goto('/monitoring')
  await expect(page).toHaveURL(/\/auth$/)
})
