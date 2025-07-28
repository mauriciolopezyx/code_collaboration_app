import { NextResponse } from "next/server"
import type { NextRequest } from "next/server"

export function middleware(request: NextRequest) {

    const token = request.cookies.get("jwt")?.value
    if (!token) {
        console.log("redirecting user since no token found")
        const loginUrl = new URL("/login", request.url)
        loginUrl.searchParams.set("redirect", request.nextUrl.pathname)
        return NextResponse.redirect(loginUrl)
    }
    console.log("Found token!")
    
    return NextResponse.next()
}

export const config = {
  matcher: ['/settings/:path*', '/editor/:path*', '/', '/reset-password/:path*'],
}