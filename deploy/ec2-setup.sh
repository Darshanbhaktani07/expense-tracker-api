#!/bin/bash
# Run this ONCE on a fresh EC2 instance (Amazon Linux 2023) to prepare it to run
# the containerized app. After this, GitHub Actions (or you manually) can
# `docker pull` + `docker run` the image from ECR.

set -e

echo "Updating system packages..."
sudo dnf update -y

echo "Installing Docker..."
sudo dnf install -y docker
sudo systemctl enable docker
sudo systemctl start docker
sudo usermod -aG docker ec2-user

echo "Installing AWS CLI (usually preinstalled on Amazon Linux, but just in case)..."
if ! command -v aws &> /dev/null; then
    sudo dnf install -y awscli
fi

echo "Docker version:"
docker --version

echo ""
echo "Setup complete. Log out and back in (or run 'newgrp docker') for the group change to take effect."
echo "Next: authenticate Docker with ECR, then pull and run the image (see deploy/run-container.sh)."
