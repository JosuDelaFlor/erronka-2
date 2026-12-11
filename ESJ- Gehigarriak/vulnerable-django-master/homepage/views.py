from django.shortcuts import get_object_or_404, render, redirect
from .models import Article
from django.core.paginator import Paginator
from django.db.models import Q
from django.contrib.auth.decorators import login_required
from django.views.decorators.http import require_http_methods
from . import forms



# Create your views here.

def indexHome(request):
    articles = Paginator(Article.objects.select_related('author').order_by('-date', '-pk'), 10)
    context = {
        'articles': articles.get_page(request.GET.get('page'))
    }
    return render(request, 'homepage/index.html', context)

def article_details(request, slug):
    article = get_object_or_404(Article, slug=slug)
    context = {
        'article': article
    }
    return render(request, 'homepage/post.html', context)

def about(request):
    return render(request, 'homepage/about.html')

@login_required(login_url='accounts:login')
def share_article(request):
    if request.method == 'POST':
        form = forms.CreateArticle(request.POST, request.FILES)
        if form.is_valid():
            #save article to db
            instance = form.save(commit=False)
            instance.author = request.user
            instance.save()
            return redirect('articles:home')
    else:
        form = forms.CreateArticle()
    context = {
        'form':form,
    }
    return render(request, 'homepage/share.html', context)

@require_http_methods(['GET', 'HEAD', 'POST'])
def search_articles(request):
    params = request.POST if request.method == 'POST' else request.GET
    query = params.get('query', '').strip()[:200]
    results = Article.objects.select_related('author').order_by('-date', '-pk')
    if query:
        results = results.filter(Q(title__icontains=query) | Q(body__icontains=query))
    response = render(request, 'homepage/search.html', {
        'results': Paginator(results, 10).get_page(params.get('page')),
        'query': query,
    })
    if 'search_cookie' in request.COOKIES:
        response.delete_cookie('search_cookie')
    return response

    
    
