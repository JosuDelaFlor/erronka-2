from django.contrib.auth import login, logout
from django.contrib.auth.forms import AuthenticationForm, UserCreationForm
from django.shortcuts import redirect, render
from django.utils.http import url_has_allowed_host_and_scheme
from django.views.decorators.http import require_http_methods, require_POST


@require_http_methods(['GET', 'HEAD', 'POST'])
def signup_view(request):
    form = UserCreationForm(request.POST if request.method == 'POST' else None)
    if request.method == 'POST' and form.is_valid():
        login(request, form.save())
        return redirect('articles:home')
    return render(request, 'account/signup.html', {'form': form})


@require_http_methods(['GET', 'HEAD', 'POST'])
def login_view(request):
    submitted = request.method == 'POST'
    form = AuthenticationForm(request, data=request.POST if submitted else None)
    destination = (request.POST if submitted else request.GET).get('next', '')
    if submitted and form.is_valid():
        login(request, form.get_user())
        if request.POST.get('remember_me') != 'on':
            request.session.set_expiry(0)
        if destination.startswith('/') and url_has_allowed_host_and_scheme(
            destination, allowed_hosts={request.get_host()}, require_https=request.is_secure(),
        ):
            return redirect(destination)
        return redirect('articles:home')
    return render(request, 'account/login.html', {'form': form, 'next': destination})


@require_POST
def logout_view(request):
    logout(request)
    return redirect('articles:home')
