<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Login</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <style>
        body { 
            background: #ffffff; 
            height: 100vh; 
            display: flex; 
            align-items: center; 
            justify-content: center; 
        }
        .login-container { 
            max-width: 400px; 
            padding: 2rem; 
        }
    </style>
</head>
<body>
    <div class="login-container">
        <div class="text-center mb-4">
            <i class="fas fa-leaf text-success fa-3x mb-2"></i>
            <h3 class="text-primary">Spring Security Login</h3>
        </div>
        
        <div class="alert alert-danger d-none" id="error-message">
            Invalid credentials. Please try again.
        </div>
        
        <form action="${pageContext.request.contextPath}/login" method="post">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            
            <div class="mb-3">
                <label class="form-label">Username</label>
                <input type="text" class="form-control" name="username" required>
            </div>
            
            <div class="mb-3">
                <label class="form-label">Password</label>
                <input type="password" class="form-control" name="password" required>
            </div>
            
            <button type="submit" class="btn btn-primary w-100 mb-3">Login</button>
        </form>
        
        <hr>
        
        <a href="${pageContext.request.contextPath}/oauth2/authorization/google" class="btn btn-outline-secondary w-100 mb-2">
            <img src="https://developers.google.com/identity/images/g-logo.png" alt="Google" width="20" height="20" class="me-2">
            Login with Google
        </a>     
      
        <!-- Support Note -->
        <div class="text-center mt-4 text-muted" style="font-size: 13px;">
            <p class="mb-2 fw-bold">Supported Authentication Methods:</p>
            <div class="text-center">
                <div class="mb-1">
                    <i class="fas fa-database text-primary me-1"></i> Database Login
                </div>
                <div class="mb-1">
                    <i class="fas fa-server text-success me-1"></i> LDAP Login
                </div>
                <div class="mb-1">
                    <i class="fab fa-google text-danger me-1"></i> OAuth2 Login
                </div>
                <div class="mb-1">
                    <i class="fas fa-key text-warning me-1"></i> JWT for APIs
                </div>
            </div>
        </div>
    </div>
    <script>
        if (new URLSearchParams(window.location.search).has('error')) {
            document.getElementById('error-message').classList.remove('d-none');
        }
    </script>
</body>
</html>
