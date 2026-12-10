from django.db import migrations, models


def rename_duplicate_slugs(apps, schema_editor):
    article = apps.get_model('homepage', 'Article')
    articles = article.objects.using(schema_editor.connection.alias)
    occupied = set(articles.values_list('slug', flat=True))
    seen = set()
    max_length = article._meta.get_field('slug').max_length
    for pk, slug in articles.order_by('pk').values_list('pk', 'slug'):
        if slug not in seen:
            seen.add(slug)
            continue
        suffix_number = 2
        while True:
            suffix = f'-{suffix_number}'
            replacement = slug[:max_length - len(suffix)] + suffix
            if replacement not in occupied:
                break
            suffix_number += 1
        occupied.add(replacement)
        articles.filter(pk=pk).update(slug=replacement)


class Migration(migrations.Migration):
    dependencies = [('homepage', '0005_article_author')]
    operations = [
        migrations.RunPython(rename_duplicate_slugs, migrations.RunPython.noop),
        migrations.AlterField('article', 'slug', models.SlugField(unique=True)),
    ]
