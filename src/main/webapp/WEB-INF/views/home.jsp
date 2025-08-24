<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Dashboard</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <style>
        .sidebar { height: 100vh; position: fixed; width: 250px; background: #343a40; }
        .main-content { margin-left: 250px; }
        .navbar { margin-left: 250px; }
    </style>
</head>
<body>
    <!-- Sidebar -->
    <div class="sidebar text-white p-3">
        <h5><i class="fas fa-shield-alt me-2"></i>Security Portal</h5>
        <hr>
        <ul class="nav flex-column">
            <li class="nav-item mb-2">
                <a class="nav-link text-white active" href="#" onclick="showDashboard()"><i class="fas fa-home me-2"></i>Dashboard</a>
            </li>
            <li class="nav-item mb-2">
                <a class="nav-link text-white" href="#" onclick="showProfile()"><i class="fas fa-user me-2"></i>Profile</a>
            </li>
        </ul>
    </div>

    <!-- Top Navbar -->
    <nav class="navbar navbar-expand-lg navbar-light bg-light border-bottom">
        <div class="container-fluid">
            <span class="navbar-brand mb-0 h1" id="page-title">Dashboard</span>
            <div class="d-flex align-items-center">
                <span class="me-3">Welcome, <strong>${name}</strong></span>
                <form action="logout" method="post" class="d-inline">
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                    <button class="btn btn-outline-danger btn-sm" type="submit">
                        <i class="fas fa-sign-out-alt me-1"></i>Logout
                    </button>
                </form>
            </div>
        </div>
    </nav>

    <!-- Main Content -->
    <div class="main-content p-4">
        <div id="dashboard-content">
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-body">
                            <h4 class="card-title">User Information</h4>
                            <div class="row">
                                <div class="col-md-6">
                                    <p><strong>Name:</strong> ${name}</p>
                                    <p><strong>Email:</strong> ${email}</p>
                                </div>
                                <div class="col-md-6">
                                    <p><strong>Authentication Type:</strong></p>
                                    <p><span class="badge bg-primary">${authtype}</span></p>
                                    <p><strong>Authorities:</strong></p>
                                    <p>
                                        <span class="badge bg-secondary text-truncate" style="max-width: 180px; display: inline-block; overflow: hidden; white-space: nowrap; text-overflow: ellipsis;">
                                            ${authorities}
                                        </span>
                                    </p>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
        
        <div id="profile-content" style="display: none;">
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-body">
                            <h4 class="card-title">Profile Details</h4>
                            <div class="row">
                                <div class="col-md-8">
                                    <h5>${name}</h5>
                                    <p class="text-muted">${email}</p>
                                    <hr>
                                    <p><strong>Authentication Method:</strong> ${authtype}</p>
                                    <p><strong>User Roles:</strong> ${authorities}</p>
                                    <p><strong>Account Status:</strong> <span class="badge bg-success">Active</span></p>
                                </div>
                                <div class="col-md-4 text-center">
                                    <i class="fas fa-user-circle fa-5x text-muted mb-3"></i>
                                    <p class="text-muted">Profile Avatar</p>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <script>
        function showDashboard() {
            document.getElementById('dashboard-content').style.display = 'block';
            document.getElementById('profile-content').style.display = 'none';
            document.getElementById('page-title').textContent = 'Dashboard';
            
            // Update active state
            document.querySelectorAll('.nav-link').forEach(link => link.classList.remove('active'));
            event.target.classList.add('active');
        }
        
        function showProfile() {
            document.getElementById('dashboard-content').style.display = 'none';
            document.getElementById('profile-content').style.display = 'block';
            document.getElementById('page-title').textContent = 'Profile';
            
            // Update active state
            document.querySelectorAll('.nav-link').forEach(link => link.classList.remove('active'));
            event.target.classList.add('active');
        }
    </script>
</body>
</html>
