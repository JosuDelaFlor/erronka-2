from django.contrib.auth.models import User
from django.test import TestCase
from django.urls import reverse

from .models import Article


class ArticleViewsTests(TestCase):
    @classmethod
    def setUpTestData(cls):
        author = User.objects.create_user(username='editor')
        Article.objects.create(title='Apple pie', body='Article body', slug='apple-pie', author=author)

    def test_search_accepts_get_and_post_and_expires_obsolete_cookie(self):
        path = reverse('articles:search')
        self.client.cookies['search_cookie'] = 'obsolete'
        response = self.client.get(path, {'query': 'pie'})
        self.assertContains(response, 'Apple pie')
        self.assertEqual(response.cookies['search_cookie']['max-age'], 0)
        self.assertContains(self.client.post(path, {'query': 'pie'}), 'Apple pie')
        self.assertContains(self.client.get(path, {'query': 'other'}), 'No matching posts.')

    def test_missing_image_is_optional_and_unknown_slug_is_404(self):
        self.assertContains(self.client.get(reverse('articles:home')), 'Apple pie')
        self.assertContains(self.client.get(reverse('articles:detail', args=['apple-pie'])), 'Apple pie')
        self.assertEqual(self.client.get(reverse('articles:detail', args=['not-found'])).status_code, 404)

    def test_anonymous_publish_redirects_to_login(self):
        path = reverse('articles:share')
        self.assertRedirects(self.client.get(path), reverse('accounts:login') + '?next=' + path)
