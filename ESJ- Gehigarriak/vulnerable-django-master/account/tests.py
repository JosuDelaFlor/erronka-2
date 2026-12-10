from django.contrib.auth.models import User
from django.test import TestCase
from django.urls import reverse


class AccountViewsTests(TestCase):
    password = 'Example testing passphrase 51!'

    @classmethod
    def setUpTestData(cls):
        User.objects.create_user(username='existing-user', password=cls.password)

    def test_signup_preserves_submitted_username_and_error(self):
        response = self.client.post(reverse('accounts:signup'), {
            'username': 'existing-user', 'password1': self.password, 'password2': self.password,
        })
        self.assertContains(response, 'value="existing-user"')
        self.assertIn('username', response.context['form'].errors)

    def test_login_preserves_local_destination_and_remember_option(self):
        destination = reverse('articles:share')
        response = self.client.post(reverse('accounts:login'), {
            'username': 'existing-user', 'password': self.password,
            'next': destination, 'remember_me': 'on',
        })
        self.assertRedirects(response, destination)
        self.assertFalse(self.client.session.get_expire_at_browser_close())

    def test_logout_requires_post(self):
        self.client.force_login(User.objects.get(username='existing-user'))
        path = reverse('accounts:logout')
        self.assertEqual(self.client.get(path).status_code, 405)
        self.assertRedirects(self.client.post(path), reverse('articles:home'))
